package com.hospital.queue.dto;

import com.hospital.queue.model.EmergencyLevel;
import com.hospital.queue.model.Patient;

import java.util.List;

/** Result of changing a patient's priority: shows how the heap moved the patient. */
public record PriorityChangeResult(
        Patient patient,
        EmergencyLevel previousLevel,
        EmergencyLevel newLevel,
        int previousHeapIndex,
        int newHeapIndex,
        int newQueuePosition,
        boolean changed,
        List<String> trace) {
}
