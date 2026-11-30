package com.hospital.queue.dto;

import com.hospital.queue.model.Patient;

/** Result of a HashMap lookup, including how the key was hashed. */
public record LookupResult(
        boolean found,
        String key,
        int keyHash,
        int spreadHash,
        int bucket,
        int capacity,
        int mapSize,
        long nanoseconds,
        Patient patient) {
}
