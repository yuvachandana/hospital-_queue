package com.hospital.queue.service;

import com.hospital.queue.dsa.PatientPriorityQueue;
import com.hospital.queue.dto.DischargeRequest;
import com.hospital.queue.dto.HashMapSnapshot;
import com.hospital.queue.dto.HeapSnapshot;
import com.hospital.queue.dto.LookupResult;
import com.hospital.queue.dto.PatientRequest;
import com.hospital.queue.dto.PriorityChangeResult;
import com.hospital.queue.dto.QueueEntry;
import com.hospital.queue.dto.Statistics;
import com.hospital.queue.exception.DuplicatePatientException;
import com.hospital.queue.exception.EmptyQueueException;
import com.hospital.queue.exception.InvalidStateException;
import com.hospital.queue.exception.PatientNotFoundException;
import com.hospital.queue.exception.ValidationException;
import com.hospital.queue.model.EmergencyLevel;
import com.hospital.queue.model.Patient;
import com.hospital.queue.model.PatientStatus;
import com.hospital.queue.repository.PatientRepository;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.LocalDateTime;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Pattern;

/**
 * Business logic. This class is the glue between the two data structures:
 *
 * <pre>
 *   register  -> HashMap (repository)  +  Heap (priorityQueue)
 *   search    -> HashMap only          (average O(1))
 *   treatNext -> Heap.extractMin()     (O(log n))
 *   priority  -> HashMap lookup + Heap.update()  (O(log n))
 * </pre>
 *
 * All public methods are synchronized because the heap and the map are shared state
 * and are not thread-safe.
 */
@Service
public class PatientService {

    private static final Pattern ID_PATTERN = Pattern.compile("^[A-Z][A-Z0-9-]{1,14}$");
    private static final Pattern PHONE_PATTERN = Pattern.compile("^\\+?[0-9]{10,13}$");
    private static final Pattern NAME_PATTERN = Pattern.compile("^[\\p{L}][\\p{L} .'-]{1,59}$");
    private static final int MAX_AGE = 120;

    private final PatientRepository repository;
    private final PatientPriorityQueue queue;

    private long sequenceCounter = 0;
    private String lastOperation = "No operation yet";

    public PatientService(PatientRepository repository, PatientPriorityQueue queue) {
        this.repository = repository;
        this.queue = queue;
    }

    // =====================================================================
    //  REGISTER / READ / UPDATE / DELETE
    // =====================================================================

    /** Register: validate -> HashMap.put -> Heap.insert. */
    public synchronized Patient register(PatientRequest request) {
        Map<String, String> errors = validate(request, true);
        if (!errors.isEmpty()) {
            throw new ValidationException(errors);
        }
        String id = normalizeId(request.id());
        if (repository.exists(id)) {
            throw new DuplicatePatientException(id);
        }
        Patient patient = new Patient(
                id,
                request.name().trim(),
                request.age(),
                normalizeGender(request.gender()),
                normalizePhone(request.phone()),
                EmergencyLevel.parse(request.emergencyLevel()),
                request.symptoms().trim(),
                parseArrival(request.arrivalTime()),
                cleanDoctor(request.assignedDoctor()),
                ++sequenceCounter);

        repository.add(patient);   // 1) HashMap  : ID -> record
        queue.enqueue(patient);    // 2) Heap     : ordered by priority/arrival
        lastOperation = "INSERT " + id + " (" + patient.getEmergencyLabel() + ", priority " + patient.getPriority() + ")";
        return patient;
    }

    /** Filter patients; all filters optional. status/level must be valid enum names when supplied. */
    public synchronized List<Patient> search(String status, String level, String text) {
        PatientStatus statusFilter = null;
        EmergencyLevel levelFilter = null;
        if (status != null && !status.isBlank()) {
            statusFilter = PatientStatus.parse(status);
            if (statusFilter == null) {
                throw new ValidationException("status", "Unknown status '" + status + "'. Use WAITING, IN_TREATMENT or COMPLETED.");
            }
        }
        if (level != null && !level.isBlank()) {
            levelFilter = EmergencyLevel.parse(level);
            if (levelFilter == null) {
                throw new ValidationException("level", "Unknown emergency level '" + level + "'.");
            }
        }
        String needle = text == null ? "" : text.trim().toLowerCase(Locale.ROOT);
        List<Patient> result = new ArrayList<>();
        for (Patient p : repository.findAll()) {
            if (statusFilter != null && p.getStatus() != statusFilter) continue;
            if (levelFilter != null && p.getEmergencyLevel() != levelFilter) continue;
            if (!needle.isEmpty() && !matches(p, needle)) continue;
            result.add(p);
        }
        return result;
    }

    private boolean matches(Patient p, String needle) {
        return p.getId().toLowerCase(Locale.ROOT).contains(needle)
                || p.getName().toLowerCase(Locale.ROOT).contains(needle)
                || p.getPhone().contains(needle)
                || (p.getAssignedDoctor() != null && p.getAssignedDoctor().toLowerCase(Locale.ROOT).contains(needle));
    }

    /** Find one patient through the HashMap. */
    public synchronized Patient getPatient(String id) {
        Patient patient = repository.findById(normalizeKey(id));
        if (patient == null) {
            throw new PatientNotFoundException(id);
        }
        return patient;
    }

    /** Edit personal details. Emergency level and arrival time are changed through other operations. */
    public synchronized Patient updateDetails(String id, PatientRequest request) {
        Patient patient = getPatient(id);
        Map<String, String> errors = validate(request, false);
        if (request.id() != null && !request.id().isBlank() && !patient.getId().equals(normalizeKey(request.id()))) {
            errors.put("id", "Patient ID cannot be changed.");
        }
        if (!errors.isEmpty()) {
            throw new ValidationException(errors);
        }
        patient.setName(request.name().trim());
        patient.setAge(request.age());
        patient.setGender(normalizeGender(request.gender()));
        patient.setPhone(normalizePhone(request.phone()));
        patient.setSymptoms(request.symptoms().trim());
        patient.setAssignedDoctor(cleanDoctor(request.assignedDoctor()));
        repository.update(patient);

        // Optional: allow the level to be sent in the same request, but route it through the heap.
        if (request.emergencyLevel() != null && !request.emergencyLevel().isBlank()) {
            EmergencyLevel requested = EmergencyLevel.parse(request.emergencyLevel());
            if (requested != null && requested != patient.getEmergencyLevel() && patient.getStatus() == PatientStatus.WAITING) {
                changePriority(patient.getId(), requested.name());
            }
        }
        lastOperation = "UPDATE DETAILS " + patient.getId();
        return patient;
    }

    /** Delete from the HashMap and (if waiting) from the heap. */
    public synchronized void delete(String id) {
        Patient patient = getPatient(id);
        if (patient.getStatus() == PatientStatus.WAITING) {
            queue.remove(patient.getId());   // O(log n) thanks to the heap's position map
        }
        repository.remove(patient.getId());
        lastOperation = "DELETE " + patient.getId();
    }

    // =====================================================================
    //  QUEUE OPERATIONS
    // =====================================================================

    /** Entire waiting queue in treatment order (position 1 = next). */
    public synchronized List<QueueEntry> getQueue() {
        List<QueueEntry> entries = new ArrayList<>();
        int position = 1;
        for (Patient p : queue.toOrderedList()) {
            entries.add(new QueueEntry(position++, queue.indexOf(p.getId()), p));
        }
        return entries;
    }

    /** Peek at the next patient (heap root) without removing. O(1). */
    public synchronized Patient peekNext() {
        if (queue.isEmpty()) {
            throw new EmptyQueueException();
        }
        return queue.peek();
    }

    /** Treat next: extractMin from the heap, mark IN_TREATMENT. O(log n). */
    public synchronized Patient treatNext() {
        if (queue.isEmpty()) {
            throw new EmptyQueueException();
        }
        Patient patient = queue.dequeue();
        patient.setStatus(PatientStatus.IN_TREATMENT);
        patient.setTreatmentStartTime(LocalDateTime.now());
        lastOperation = "EXTRACT-MIN -> " + patient.getId() + " (" + patient.getEmergencyLabel() + ") sent to treatment";
        return patient;
    }

    /** Change priority: HashMap lookup, mutate level, re-position in the heap. O(log n). */
    public synchronized PriorityChangeResult changePriority(String id, String newLevelText) {
        Patient patient = getPatient(id);
        EmergencyLevel newLevel = EmergencyLevel.parse(newLevelText);
        if (newLevel == null) {
            throw new ValidationException("emergencyLevel",
                    "Emergency level is required and must be one of CRITICAL, EMERGENCY, URGENT, SEMI_URGENT, NORMAL.");
        }
        if (patient.getStatus() != PatientStatus.WAITING) {
            throw new InvalidStateException("Only WAITING patients can change priority. "
                    + patient.getId() + " is " + patient.getStatus().getLabel() + ".");
        }
        EmergencyLevel previous = patient.getEmergencyLevel();
        int previousIndex = queue.indexOf(patient.getId());
        if (previous == newLevel) {
            return new PriorityChangeResult(patient, previous, newLevel, previousIndex, previousIndex,
                    positionOf(patient.getId()), false, List.of("Priority unchanged - heap not modified"));
        }
        patient.setEmergencyLevel(newLevel);              // change the key...
        int newIndex = queue.reprioritize(patient.getId()); // ...then repair the heap (no full sort!)
        lastOperation = "UPDATE-PRIORITY " + patient.getId() + ": " + previous.getLabel() + " -> " + newLevel.getLabel();
        return new PriorityChangeResult(patient, previous, newLevel, previousIndex, newIndex,
                positionOf(patient.getId()), true, queue.getLastTrace());
    }

    /** Discharge: IN_TREATMENT -> COMPLETED. */
    public synchronized Patient discharge(String id, DischargeRequest request) {
        Patient patient = getPatient(id);
        if (patient.getStatus() == PatientStatus.WAITING) {
            throw new InvalidStateException("Patient " + patient.getId()
                    + " is still waiting. Treat the patient first, then discharge.");
        }
        if (patient.getStatus() == PatientStatus.COMPLETED) {
            throw new InvalidStateException("Patient " + patient.getId() + " is already discharged.");
        }
        if (request != null) {
            if (request.treatmentNotes() != null && request.treatmentNotes().length() > 500) {
                throw new ValidationException("treatmentNotes", "Treatment notes must be at most 500 characters.");
            }
            if (request.treatmentNotes() != null && !request.treatmentNotes().isBlank()) {
                patient.setTreatmentNotes(request.treatmentNotes().trim());
            }
            if (request.assignedDoctor() != null && !request.assignedDoctor().isBlank()) {
                patient.setAssignedDoctor(cleanDoctor(request.assignedDoctor()));
            }
        }
        patient.setStatus(PatientStatus.COMPLETED);
        patient.setDischargeTime(LocalDateTime.now());
        lastOperation = "DISCHARGE " + patient.getId();
        return patient;
    }

    // =====================================================================
    //  STATISTICS + VISUALIZATION DATA
    // =====================================================================

    public synchronized Statistics getStatistics() {
        Map<String, Integer> all = emptyLevelMap();
        Map<String, Integer> waitingByLevel = emptyLevelMap();
        int waiting = 0, inTreatment = 0, completed = 0;
        double waitSumTreated = 0, waitSumCurrent = 0, longestCurrent = 0, treatmentSum = 0;
        int treatedCount = 0, completedCount = 0;

        for (Patient p : repository.findAll()) {
            all.merge(p.getEmergencyLevel().name(), 1, Integer::sum);
            double waitMinutes = p.getWaitingSeconds() / 60.0;
            switch (p.getStatus()) {
                case WAITING -> {
                    waiting++;
                    waitingByLevel.merge(p.getEmergencyLevel().name(), 1, Integer::sum);
                    waitSumCurrent += waitMinutes;
                    longestCurrent = Math.max(longestCurrent, waitMinutes);
                }
                case IN_TREATMENT -> {
                    inTreatment++;
                    treatedCount++;
                    waitSumTreated += waitMinutes;
                }
                case COMPLETED -> {
                    completed++;
                    treatedCount++;
                    completedCount++;
                    waitSumTreated += waitMinutes;
                    Long t = p.getTreatmentSeconds();
                    treatmentSum += t == null ? 0 : t / 60.0;
                }
            }
        }
        return new Statistics(
                repository.count(), waiting, inTreatment, completed,
                waitingByLevel.get("CRITICAL"), waitingByLevel.get("EMERGENCY"),
                all, waitingByLevel,
                round1(treatedCount == 0 ? 0 : waitSumTreated / treatedCount),
                round1(waiting == 0 ? 0 : waitSumCurrent / waiting),
                round1(longestCurrent),
                round1(completedCount == 0 ? 0 : treatmentSum / completedCount),
                queue.size());
    }

    /** The raw heap array, with parent/child indexes, for the tree drawing. */
    public synchronized HeapSnapshot getHeapSnapshot() {
        List<Patient> array = queue.toHeapArray();
        int n = array.size();
        List<HeapSnapshot.HeapNode> nodes = new ArrayList<>();
        for (int i = 0; i < n; i++) {
            Patient p = array.get(i);
            int left = 2 * i + 1;
            int right = 2 * i + 2;
            nodes.add(new HeapSnapshot.HeapNode(
                    i, i == 0 ? -1 : (i - 1) / 2,
                    left < n ? left : -1, right < n ? right : -1,
                    p.getId(), p.getName(), p.getEmergencyLevel().name(), p.getPriority(),
                    p.getArrivalTime().toString()));
        }
        return new HeapSnapshot(n, nodes, lastOperation, queue.getLastTrace(), queue.getLastTouched());
    }

    /** Remove every WAITING patient: empties the heap and deletes their records. */
    public synchronized int clearHeap() {
        List<Patient> waitingPatients = new ArrayList<>(queue.toHeapArray());
        queue.clear();
        for (Patient p : waitingPatients) {
            repository.remove(p.getId());
        }
        lastOperation = "CLEAR HEAP (" + waitingPatients.size() + " waiting patients removed)";
        return waitingPatients.size();
    }

    public synchronized HashMapSnapshot getHashMapSnapshot() {
        List<HashMapSnapshot.Entry> entries = new ArrayList<>();
        for (Patient p : repository.findAll()) {
            entries.add(new HashMapSnapshot.Entry(
                    p.getId(), p.getId().hashCode(), PatientRepository.spreadHash(p.getId()),
                    repository.bucketIndex(p.getId()), p.getName(), p.getEmergencyLevel().name(), p.getStatus().name()));
        }
        entries.sort(Comparator.comparingInt(HashMapSnapshot.Entry::bucket).thenComparing(HashMapSnapshot.Entry::key));
        return new HashMapSnapshot(repository.count(), repository.tableCapacity(), 0.75, entries);
    }

    /** HashMap lookup that also reports how the key was hashed and how long the lookup took. */
    public synchronized LookupResult lookup(String rawId) {
        String key = normalizeKey(rawId);
        if (key.isEmpty()) {
            throw new ValidationException("id", "Enter a Patient ID to search.");
        }
        long start = System.nanoTime();
        Patient patient = repository.findById(key);       // <-- the O(1) HashMap.get
        long elapsed = System.nanoTime() - start;
        return new LookupResult(patient != null, key, key.hashCode(), PatientRepository.spreadHash(key),
                repository.bucketIndex(key), repository.tableCapacity(), repository.count(), elapsed, patient);
    }

    // =====================================================================
    //  DEMO DATA / RESET
    // =====================================================================

    /** Registers 10 demo patients (skips IDs that already exist). Returns how many were added. */
    public synchronized int loadDemoData() {
        // id, name, age, gender, phone, level, symptoms, minutes ago, doctor
        Object[][] demo = {
                {"P001", "Rahul Sharma", 58, "Male", "9876543210", "CRITICAL", "Severe chest pain, sweating, shortness of breath", 45, "Dr. Mehta"},
                {"P002", "Anita Verma", 24, "Female", "9123456780", "NORMAL", "Mild cold and sore throat", 42, null},
                {"P003", "Suresh Kumar", 41, "Male", "9988776655", "EMERGENCY", "Deep leg wound with heavy bleeding", 38, "Dr. Rao"},
                {"P004", "Priya Nair", 33, "Female", "9090909090", "URGENT", "High fever for 3 days with vomiting", 35, null},
                {"P005", "Mohammed Ali", 67, "Male", "9012345678", "CRITICAL", "Unconscious after a fall, head injury", 30, "Dr. Mehta"},
                {"P006", "Kavya Reddy", 19, "Female", "9345678901", "SEMI_URGENT", "Sprained ankle, swelling", 27, null},
                {"P007", "Arjun Singh", 29, "Male", "9456789012", "NORMAL", "Back pain for two weeks", 22, null},
                {"P008", "Lakshmi Iyer", 72, "Female", "9567890123", "EMERGENCY", "Stroke symptoms: slurred speech, weak left arm", 18, "Dr. Rao"},
                {"P009", "Deepak Joshi", 8, "Male", "9678901234", "URGENT", "Asthma attack, difficulty breathing", 12, null},
                {"P010", "Sneha Patel", 36, "Female", "9789012345", "CRITICAL", "Severe allergic reaction, throat swelling", 6, "Dr. Kapoor"}
        };
        int added = 0;
        LocalDateTime now = LocalDateTime.now();
        for (Object[] row : demo) {
            if (repository.exists((String) row[0])) {
                continue;
            }
            PatientRequest request = new PatientRequest(
                    (String) row[0], (String) row[1], (Integer) row[2], (String) row[3], (String) row[4],
                    (String) row[5], (String) row[6], now.minusMinutes((Integer) row[7]).withNano(0).toString(),
                    (String) row[8]);
            register(request);
            added++;
        }
        lastOperation = "LOAD DEMO DATA (" + added + " patients inserted)";
        return added;
    }

    /** Wipe everything: map, heap and counters. */
    public synchronized void reset() {
        repository.clear();
        queue.clear();
        sequenceCounter = 0;
        lastOperation = "RESET (all data cleared)";
    }

    // =====================================================================
    //  VALIDATION + HELPERS
    // =====================================================================

    private Map<String, String> validate(PatientRequest r, boolean creating) {
        Map<String, String> errors = new LinkedHashMap<>();
        if (r == null) {
            errors.put("request", "Request body is required.");
            return errors;
        }
        if (creating) {
            String id = normalizeId(r.id());
            if (id == null || id.isEmpty()) {
                errors.put("id", "Patient ID is required.");
            } else if (!ID_PATTERN.matcher(id).matches()) {
                errors.put("id", "Invalid Patient ID. Use 2-15 letters, digits or '-', starting with a letter (e.g. P001).");
            }
        }
        if (r.name() == null || r.name().isBlank()) {
            errors.put("name", "Patient name is required.");
        } else if (!NAME_PATTERN.matcher(r.name().trim()).matches()) {
            errors.put("name", "Name must be 2-60 characters and contain only letters, spaces, '.', '-' or an apostrophe.");
        }
        if (r.age() == null) {
            errors.put("age", "Age is required.");
        } else if (r.age() < 0 || r.age() > MAX_AGE) {
            errors.put("age", "Age must be a whole number between 0 and " + MAX_AGE + ".");
        }
        if (r.gender() == null || normalizeGender(r.gender()) == null) {
            errors.put("gender", "Gender is required (Male, Female or Other).");
        }
        if (r.phone() == null || r.phone().isBlank()) {
            errors.put("phone", "Phone number is required.");
        } else if (!PHONE_PATTERN.matcher(normalizePhone(r.phone())).matches()) {
            errors.put("phone", "Invalid phone number. Enter 10-13 digits, optionally starting with '+'.");
        }
        if (creating) {
            if (r.emergencyLevel() == null || r.emergencyLevel().isBlank()) {
                errors.put("emergencyLevel", "Emergency level is required.");
            } else if (EmergencyLevel.parse(r.emergencyLevel()) == null) {
                errors.put("emergencyLevel", "Invalid emergency level. Use CRITICAL, EMERGENCY, URGENT, SEMI_URGENT or NORMAL.");
            }
            if (r.arrivalTime() != null && !r.arrivalTime().isBlank()) {
                try {
                    LocalDateTime arrival = LocalDateTime.parse(r.arrivalTime().trim());
                    if (arrival.isAfter(LocalDateTime.now().plusMinutes(5))) {
                        errors.put("arrivalTime", "Arrival time cannot be in the future.");
                    }
                } catch (DateTimeParseException ex) {
                    errors.put("arrivalTime", "Arrival time must be a valid date and time, e.g. 2026-10-08T14:30.");
                }
            }
        }
        if (r.symptoms() == null || r.symptoms().isBlank()) {
            errors.put("symptoms", "Symptoms are required.");
        } else if (r.symptoms().trim().length() < 3 || r.symptoms().trim().length() > 500) {
            errors.put("symptoms", "Symptoms must be between 3 and 500 characters.");
        }
        if (r.assignedDoctor() != null && r.assignedDoctor().trim().length() > 60) {
            errors.put("assignedDoctor", "Doctor name must be at most 60 characters.");
        }
        return errors;
    }

    private int positionOf(String id) {
        List<Patient> ordered = queue.toOrderedList();
        for (int i = 0; i < ordered.size(); i++) {
            if (ordered.get(i).getId().equals(id)) {
                return i + 1;
            }
        }
        return -1;
    }

    private String normalizeId(String id) {
        return id == null ? null : id.trim().toUpperCase(Locale.ROOT);
    }

    private String normalizeKey(String id) {
        return id == null ? "" : id.trim().toUpperCase(Locale.ROOT);
    }

    private String normalizePhone(String phone) {
        return phone == null ? "" : phone.replaceAll("[\\s\\-()]", "");
    }

    private String normalizeGender(String gender) {
        if (gender == null) return null;
        return switch (gender.trim().toLowerCase(Locale.ROOT)) {
            case "male", "m" -> "Male";
            case "female", "f" -> "Female";
            case "other", "o" -> "Other";
            default -> null;
        };
    }

    private String cleanDoctor(String doctor) {
        return doctor == null || doctor.isBlank() ? null : doctor.trim();
    }

    private LocalDateTime parseArrival(String text) {
        if (text == null || text.isBlank()) {
            return LocalDateTime.now().withNano(0);
        }
        return LocalDateTime.parse(text.trim());
    }

    private Map<String, Integer> emptyLevelMap() {
        Map<String, Integer> map = new LinkedHashMap<>();
        for (EmergencyLevel level : EmergencyLevel.values()) {
            map.put(level.name(), 0);
        }
        return map;
    }

    private double round1(double value) {
        return Math.round(value * 10.0) / 10.0;
    }

    /** Helper for tests/diagnostics: minutes between two instants. */
    static long minutesBetween(LocalDateTime a, LocalDateTime b) {
        return Duration.between(a, b).toMinutes();
    }
}
