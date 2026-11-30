package com.hospital.queue.dto;

import java.util.List;

/** Description of the patient HashMap for the visualization page. */
public record HashMapSnapshot(int size, int capacity, double loadFactor, List<Entry> entries) {

    public record Entry(
            String key,
            int keyHash,
            int spreadHash,
            int bucket,
            String name,
            String emergencyLevel,
            String status) {
    }
}
