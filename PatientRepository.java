package com.hospital.queue.repository;

import com.hospital.queue.model.Patient;
import org.springframework.stereotype.Repository;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * In-memory patient store based on a HashMap:  Patient ID -> Patient object.
 *
 * <h2>Why a HashMap?</h2>
 * The ID is hashed to a bucket number, so we jump straight to the record without scanning a list.
 * <ul>
 *   <li>add / find / update / remove / exists : <b>average O(1)</b></li>
 *   <li>worst case O(n) if many keys collide in one bucket (very unlikely with a good hash;
 *       Java 8+ turns long buckets into balanced trees, giving O(log n))</li>
 *   <li>space: O(n)</li>
 * </ul>
 * No database is needed: the data lives in memory while the application is running.
 */
@Repository
public class PatientRepository {

    /** Same defaults as java.util.HashMap, used to describe the table in the visualization. */
    private static final int INITIAL_CAPACITY = 16;
    private static final double LOAD_FACTOR = 0.75;

    private final Map<String, Patient> patients = new HashMap<>();

    /** Add a new record. Returns false (and stores nothing) if the ID already exists.   avg O(1) */
    public boolean add(Patient patient) {
        if (patients.containsKey(patient.getId())) {
            return false;
        }
        patients.put(patient.getId(), patient);
        return true;
    }

    /** Find by ID, or null.   avg O(1) */
    public Patient findById(String id) {
        return id == null ? null : patients.get(id);
    }

    /** Replace the record stored under the patient's ID. Returns false if it does not exist.   avg O(1) */
    public boolean update(Patient patient) {
        if (!patients.containsKey(patient.getId())) {
            return false;
        }
        patients.put(patient.getId(), patient);
        return true;
    }

    /** Remove and return the record, or null.   avg O(1) */
    public Patient remove(String id) {
        return id == null ? null : patients.remove(id);
    }

    /** Is there a patient with this ID?   avg O(1) */
    public boolean exists(String id) {
        return id != null && patients.containsKey(id);
    }

    /** All patients, oldest registration first.   O(n log n) for the sort. */
    public List<Patient> findAll() {
        List<Patient> all = new ArrayList<>(patients.values());
        all.sort((a, b) -> Long.compare(a.getSequence(), b.getSequence()));
        return all;
    }

    public int count() {
        return patients.size();
    }

    public void clear() {
        patients.clear();
    }

    // ---------- helpers that describe the hash table (for the DSA visualization) ----------

    /**
     * Approximate table size of the internal java.util.HashMap: starts at 16 and doubles
     * every time size exceeds capacity * 0.75.
     */
    public int tableCapacity() {
        int capacity = INITIAL_CAPACITY;
        while (patients.size() > capacity * LOAD_FACTOR) {
            capacity *= 2;
        }
        return capacity;
    }

    /** Same "spread" step as java.util.HashMap.hash(): h ^ (h >>> 16). */
    public static int spreadHash(String key) {
        int h = key.hashCode();
        return h ^ (h >>> 16);
    }

    /** Bucket number = spreadHash & (capacity - 1)  (capacity is a power of two). */
    public int bucketIndex(String key) {
        return spreadHash(key) & (tableCapacity() - 1);
    }
}
