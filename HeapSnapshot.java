package com.hospital.queue.dto;

import java.util.List;

/** Everything the DSA Visualization page needs to draw the heap. */
public record HeapSnapshot(
        int size,
        List<HeapNode> nodes,
        String lastOperation,
        List<String> trace,
        List<String> touched) {

    /** One slot of the heap array. */
    public record HeapNode(
            int index,
            int parentIndex,
            int leftIndex,
            int rightIndex,
            String patientId,
            String name,
            String emergencyLevel,
            int priority,
            String arrivalTime) {
    }
}
