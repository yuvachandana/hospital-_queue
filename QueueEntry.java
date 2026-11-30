package com.hospital.queue.dto;

import com.hospital.queue.model.Patient;

/**
 * One row of the waiting queue.
 *
 * @param position  1 = treated next (order obtained by extracting from the heap)
 * @param heapIndex index of the patient inside the raw heap array
 */
public record QueueEntry(int position, int heapIndex, Patient patient) {
}
