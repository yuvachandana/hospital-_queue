package com.hospital.queue.dsa;

import com.hospital.queue.model.Patient;
import org.springframework.stereotype.Component;

import java.util.Comparator;
import java.util.List;
import java.util.NoSuchElementException;

/**
 * Emergency patient PRIORITY QUEUE built on top of our own {@link MinHeap}.
 *
 * <h2>Ordering rule (the comparator)</h2>
 * <ol>
 *   <li>Lower priority number first (CRITICAL = 1 ... NORMAL = 5).</li>
 *   <li>If priorities are equal: EARLIER arrival time first (first come, first served).</li>
 *   <li>If arrival time is also equal: lower registration sequence first (deterministic tie-break).</li>
 * </ol>
 *
 * A normal FIFO queue only looks at arrival order; a priority queue looks at urgency first.
 * That is why a critical patient who arrives late still jumps ahead of a normal patient who arrived early.
 */
@Component
public class PatientPriorityQueue {

    /** The comparison used by the heap: priority -> arrival time -> sequence. */
    public static final Comparator<Patient> TRIAGE_ORDER =
            Comparator.comparingInt(Patient::getPriority)
                    .thenComparing(Patient::getArrivalTime)
                    .thenComparingLong(Patient::getSequence);

    private final MinHeap<Patient> heap = new MinHeap<>(TRIAGE_ORDER, Patient::getId);

    /** Add a patient to the waiting queue.   O(log n) */
    public void enqueue(Patient patient) {
        heap.insert(patient);
    }

    /** Who is next? (does not remove)   O(1) */
    public Patient peek() {
        if (heap.isEmpty()) {
            throw new NoSuchElementException("The emergency queue is empty");
        }
        return heap.peek();
    }

    /** Remove and return the most urgent patient.   O(log n) */
    public Patient dequeue() {
        if (heap.isEmpty()) {
            throw new NoSuchElementException("The emergency queue is empty");
        }
        return heap.extractMin();
    }

    /**
     * Call after {@code patient.setEmergencyLevel(...)}.
     * Moves the patient up/down inside the heap.   O(log n)
     *
     * @return new heap index
     */
    public int reprioritize(String patientId) {
        return heap.update(patientId);
    }

    /** Remove a waiting patient (cancelled / deleted).   O(log n) */
    public Patient remove(String patientId) {
        return heap.removeByKey(patientId);
    }

    public boolean contains(String patientId) {
        return heap.contains(patientId);
    }

    public int indexOf(String patientId) {
        return heap.indexOf(patientId);
    }

    public boolean isEmpty() {
        return heap.isEmpty();
    }

    public int size() {
        return heap.size();
    }

    public void clear() {
        heap.clear();
    }

    /** Raw heap array (what is really stored in memory). */
    public List<Patient> toHeapArray() {
        return heap.toList();
    }

    /** Full queue in treatment order (non-destructive).   O(n log n) */
    public List<Patient> toOrderedList() {
        return heap.drainInOrder();
    }

    public List<String> getLastTrace() {
        return heap.getTrace();
    }

    public List<String> getLastTouched() {
        return heap.getTouchedKeys();
    }
}
