package com.hospital.queue.service;

import com.hospital.queue.dsa.PatientPriorityQueue;
import com.hospital.queue.dto.DischargeRequest;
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
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Tests the whole flow without Spring: register -> HashMap -> heap -> treat -> discharge. */
class PatientServiceTest {

    private PatientService service;

    @BeforeEach
    void setUp() {
        service = new PatientService(new PatientRepository(), new PatientPriorityQueue());
    }

    private PatientRequest request(String id, String level, int minutesAgo) {
        return new PatientRequest(id, "Test Patient", 35, "Male", "9876543210", level, "Chest pain",
                LocalDateTime.now().minusMinutes(minutesAgo).withNano(0).toString(), null);
    }

    private ValidationException validationFailure(PatientRequest request) {
        return assertThrows(ValidationException.class, () -> service.register(request));
    }

    // ---------------- 1. insert ----------------

    @Test
    @DisplayName("1. register stores the patient in the HashMap and the heap")
    void registerStoresPatient() {
        Patient p = service.register(request("p001", "critical", 5));
        assertEquals("P001", p.getId());                       // ID is normalised to upper case
        assertEquals(EmergencyLevel.CRITICAL, p.getEmergencyLevel());
        assertEquals(PatientStatus.WAITING, p.getStatus());
        assertEquals("P001", service.getPatient("P001").getId());   // HashMap lookup
        assertEquals("P001", service.peekNext().getId());           // heap root
        assertEquals(1, service.getStatistics().heapSize());
    }

    // ---------------- 2/3/4. ordering ----------------

    @Test
    @DisplayName("2/3. several patients: most critical first")
    void orderedByPriority() {
        service.register(request("N1", "NORMAL", 50));
        service.register(request("U1", "URGENT", 40));
        service.register(request("C1", "CRITICAL", 10));
        service.register(request("E1", "EMERGENCY", 20));
        assertEquals("C1", service.getQueue().get(0).patient().getId());
        assertEquals("E1", service.getQueue().get(1).patient().getId());
        assertEquals("N1", service.getQueue().get(3).patient().getId());
    }

    @Test
    @DisplayName("4. equal priority: earlier arrival first")
    void equalPriorityFifo() {
        service.register(request("B1", "CRITICAL", 5));
        service.register(request("A1", "CRITICAL", 30));
        service.register(request("C1", "CRITICAL", 15));
        List<QueueEntry> queue = service.getQueue();
        assertEquals("A1", queue.get(0).patient().getId());
        assertEquals("C1", queue.get(1).patient().getId());
        assertEquals("B1", queue.get(2).patient().getId());
        assertEquals(1, queue.get(0).position());
    }

    // ---------------- 5. treat next ----------------

    @Test
    @DisplayName("5. treatNext extracts the highest priority patient and marks IN_TREATMENT")
    void treatNext() {
        service.register(request("N1", "NORMAL", 30));
        service.register(request("C1", "CRITICAL", 10));
        Patient treated = service.treatNext();
        assertEquals("C1", treated.getId());
        assertEquals(PatientStatus.IN_TREATMENT, treated.getStatus());
        assertNotNull(treated.getTreatmentStartTime());
        assertEquals(1, service.getQueue().size());
        assertEquals("N1", service.peekNext().getId());
    }

    @Test
    @DisplayName("9. treating with an empty queue throws EmptyQueueException")
    void treatNextEmpty() {
        assertThrows(EmptyQueueException.class, () -> service.treatNext());
        assertThrows(EmptyQueueException.class, () -> service.peekNext());
        service.register(request("A1", "NORMAL", 1));
        service.treatNext();
        assertThrows(EmptyQueueException.class, () -> service.treatNext());
    }

    // ---------------- 6. search ----------------

    @Test
    @DisplayName("6. search by ID uses the HashMap and ignores case/spaces")
    void searchById() {
        service.register(request("P007", "URGENT", 3));
        assertEquals("P007", service.getPatient("  p007 ").getId());
        assertTrue(service.lookup("p007").found());
        assertFalse(service.lookup("P999").found());
        assertThrows(PatientNotFoundException.class, () -> service.getPatient("P999"));
    }

    // ---------------- 7. update priority ----------------

    @Test
    @DisplayName("7. URGENT -> CRITICAL moves the patient forward inside the heap")
    void changePriority() {
        service.register(request("C1", "CRITICAL", 20));
        service.register(request("U1", "URGENT", 15));
        service.register(request("N1", "NORMAL", 10));
        PriorityChangeResult result = service.changePriority("U1", "CRITICAL");
        assertTrue(result.changed());
        assertEquals(EmergencyLevel.URGENT, result.previousLevel());
        assertEquals(EmergencyLevel.CRITICAL, result.newLevel());
        assertEquals(2, result.newQueuePosition());          // after C1 (arrived earlier), before N1
        assertEquals("C1", service.treatNext().getId());
        assertEquals("U1", service.treatNext().getId());
    }

    @Test
    @DisplayName("7. same level again changes nothing; bad level is rejected")
    void changePriorityEdgeCases() {
        service.register(request("A1", "URGENT", 5));
        assertFalse(service.changePriority("A1", "URGENT").changed());
        assertThrows(ValidationException.class, () -> service.changePriority("A1", "SUPER"));
        assertThrows(ValidationException.class, () -> service.changePriority("A1", null));
    }

    @Test
    @DisplayName("updating a non-existent patient fails")
    void updateNonExistent() {
        assertThrows(PatientNotFoundException.class, () -> service.changePriority("GHOST", "CRITICAL"));
        assertThrows(PatientNotFoundException.class, () -> service.updateDetails("GHOST", request("GHOST", "CRITICAL", 1)));
        assertThrows(PatientNotFoundException.class, () -> service.discharge("GHOST", null));
        assertThrows(PatientNotFoundException.class, () -> service.delete("GHOST"));
    }

    @Test
    @DisplayName("only WAITING patients can change priority")
    void priorityOnlyWhenWaiting() {
        service.register(request("A1", "URGENT", 5));
        service.treatNext();
        assertThrows(InvalidStateException.class, () -> service.changePriority("A1", "CRITICAL"));
    }

    // ---------------- 8. delete ----------------

    @Test
    @DisplayName("8. delete removes a waiting patient from both the HashMap and the heap")
    void deleteWaitingPatient() {
        service.register(request("A1", "CRITICAL", 10));
        service.register(request("B1", "NORMAL", 5));
        service.delete("A1");
        assertThrows(PatientNotFoundException.class, () -> service.getPatient("A1"));
        assertEquals(1, service.getQueue().size());
        assertEquals("B1", service.peekNext().getId());
        assertEquals(1, service.getHeapSnapshot().size());
    }

    // ---------------- discharge / history ----------------

    @Test
    @DisplayName("discharge completes an in-treatment patient and updates statistics")
    void dischargeFlow() {
        service.register(request("A1", "CRITICAL", 10));
        assertThrows(InvalidStateException.class, () -> service.discharge("A1", null));   // still waiting
        service.treatNext();
        Patient done = service.discharge("A1", new DischargeRequest("Stable, discharged", "Dr. Rao"));
        assertEquals(PatientStatus.COMPLETED, done.getStatus());
        assertEquals("Dr. Rao", done.getAssignedDoctor());
        assertEquals("Stable, discharged", done.getTreatmentNotes());
        assertNotNull(done.getDischargeTime());
        assertThrows(InvalidStateException.class, () -> service.discharge("A1", null));   // already done
        Statistics stats = service.getStatistics();
        assertEquals(1, stats.completed());
        assertEquals(0, stats.waiting());
        assertEquals(1, service.search("COMPLETED", null, null).size());
    }

    // ---------------- 10/11. validation ----------------

    @Test
    @DisplayName("10. duplicate patient ID is rejected")
    void duplicateId() {
        service.register(request("P1", "NORMAL", 1));
        assertThrows(DuplicatePatientException.class, () -> service.register(request("p1", "CRITICAL", 1)));
        assertEquals(1, service.search(null, null, null).size());
    }

    @Test
    @DisplayName("11. empty name, bad age, bad ID, missing level, bad phone are rejected with messages")
    void invalidInput() {
        PatientRequest valid = request("P1", "NORMAL", 1);

        assertTrue(validationFailure(new PatientRequest("P1", "  ", 30, "Male", "9876543210", "NORMAL", "cough", null, null))
                .getErrors().containsKey("name"));
        assertTrue(validationFailure(new PatientRequest("P1", "Ravi", -5, "Male", "9876543210", "NORMAL", "cough", null, null))
                .getErrors().containsKey("age"));
        assertTrue(validationFailure(new PatientRequest("P1", "Ravi", 121, "Male", "9876543210", "NORMAL", "cough", null, null))
                .getErrors().containsKey("age"));
        assertTrue(validationFailure(new PatientRequest("P1", "Ravi", null, "Male", "9876543210", "NORMAL", "cough", null, null))
                .getErrors().containsKey("age"));
        assertTrue(validationFailure(new PatientRequest("1 bad id!", "Ravi", 30, "Male", "9876543210", "NORMAL", "cough", null, null))
                .getErrors().containsKey("id"));
        assertTrue(validationFailure(new PatientRequest("", "Ravi", 30, "Male", "9876543210", "NORMAL", "cough", null, null))
                .getErrors().containsKey("id"));
        assertTrue(validationFailure(new PatientRequest("P1", "Ravi", 30, "Male", "9876543210", "", "cough", null, null))
                .getErrors().containsKey("emergencyLevel"));
        assertTrue(validationFailure(new PatientRequest("P1", "Ravi", 30, "Male", "9876543210", "SUPER", "cough", null, null))
                .getErrors().containsKey("emergencyLevel"));
        assertTrue(validationFailure(new PatientRequest("P1", "Ravi", 30, "Male", "12345", "NORMAL", "cough", null, null))
                .getErrors().containsKey("phone"));
        assertTrue(validationFailure(new PatientRequest("P1", "Ravi", 30, "Male", "98765abcde", "NORMAL", "cough", null, null))
                .getErrors().containsKey("phone"));
        assertTrue(validationFailure(new PatientRequest("P1", "Ravi", 30, "Robot", "9876543210", "NORMAL", "cough", null, null))
                .getErrors().containsKey("gender"));
        assertTrue(validationFailure(new PatientRequest("P1", "Ravi", 30, "Male", "9876543210", "NORMAL", "", null, null))
                .getErrors().containsKey("symptoms"));
        assertTrue(validationFailure(new PatientRequest("P1", "Ravi", 30, "Male", "9876543210", "NORMAL", "cough", "not-a-date", null))
                .getErrors().containsKey("arrivalTime"));
        assertTrue(validationFailure(new PatientRequest("P1", "Ravi", 30, "Male", "9876543210", "NORMAL", "cough",
                LocalDateTime.now().plusDays(1).toString(), null)).getErrors().containsKey("arrivalTime"));

        assertEquals(0, service.search(null, null, null).size());   // nothing was stored
        service.register(valid);                                     // the valid one still works
        assertEquals(1, service.search(null, null, null).size());
    }

    @Test
    @DisplayName("phone numbers with spaces, dashes and +91 are accepted")
    void phoneFormats() {
        Patient p = service.register(new PatientRequest("P1", "Ravi", 30, "male", "+91 98765-43210", "normal", "cough", null, null));
        assertEquals("+919876543210", p.getPhone());
        assertEquals("Male", p.getGender());
    }

    @Test
    @DisplayName("search filters by status, level and text")
    void searchFilters() {
        service.register(request("A1", "CRITICAL", 5));
        service.register(request("B1", "NORMAL", 4));
        service.treatNext();
        assertEquals(1, service.search("IN_TREATMENT", null, null).size());
        assertEquals(1, service.search("WAITING", "NORMAL", null).size());
        assertEquals(1, service.search(null, null, "b1").size());
        assertThrows(ValidationException.class, () -> service.search("BOGUS", null, null));
    }

    // ---------------- demo + heap clear ----------------

    @Test
    @DisplayName("demo data registers 10 patients once and queue order is correct")
    void demoData() {
        assertEquals(10, service.loadDemoData());
        assertEquals(0, service.loadDemoData());          // second call adds nothing
        List<QueueEntry> queue = service.getQueue();
        assertEquals(10, queue.size());
        assertEquals("P001", queue.get(0).patient().getId());     // oldest critical
        assertEquals("P005", queue.get(1).patient().getId());
        assertEquals("P010", queue.get(2).patient().getId());
        assertEquals(EmergencyLevel.NORMAL, queue.get(9).patient().getEmergencyLevel());
    }

    @Test
    @DisplayName("clearHeap empties the heap and removes waiting records")
    void clearHeap() {
        service.loadDemoData();
        service.treatNext();
        assertEquals(9, service.clearHeap());
        assertEquals(0, service.getQueue().size());
        assertEquals(1, service.search(null, null, null).size());   // the patient in treatment remains
    }

    @Test
    @DisplayName("reset wipes everything")
    void reset() {
        service.loadDemoData();
        service.reset();
        assertEquals(0, service.getStatistics().totalPatients());
        assertEquals(0, service.getHeapSnapshot().size());
    }

    // ---------------- 12. large ----------------

    @Test
    @DisplayName("12. 5,000 patients are treated in correct priority order")
    void largeNumberOfPatients() {
        EmergencyLevel[] levels = EmergencyLevel.values();
        for (int i = 0; i < 5000; i++) {
            service.register(request("L" + i, levels[i % 5].name(), 600 - (i % 500)));
        }
        assertEquals(5000, service.getStatistics().heapSize());
        int previousPriority = 0;
        for (int i = 0; i < 5000; i++) {
            Patient p = service.treatNext();
            assertTrue(p.getPriority() >= previousPriority);
            previousPriority = p.getPriority();
        }
        assertThrows(EmptyQueueException.class, () -> service.treatNext());
    }

    @Test
    @DisplayName("statistics count patients by level and status")
    void statistics() {
        service.register(request("A1", "CRITICAL", 5));
        service.register(request("B1", "CRITICAL", 4));
        service.register(request("C1", "NORMAL", 3));
        service.treatNext();
        Statistics s = service.getStatistics();
        assertEquals(3, s.totalPatients());
        assertEquals(2, s.waiting());
        assertEquals(1, s.inTreatment());
        assertEquals(1, s.criticalWaiting());
        assertEquals(2, (int) s.byLevelAll().get("CRITICAL"));
        assertEquals(1, (int) s.byLevelAll().get("NORMAL"));
    }
}
