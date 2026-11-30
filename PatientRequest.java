package com.hospital.queue.dto;

/**
 * JSON body for registering / editing a patient.
 * Everything is received as text/number first so the service can give friendly validation messages.
 */
public record PatientRequest(
        String id,
        String name,
        Integer age,
        String gender,
        String phone,
        String emergencyLevel,
        String symptoms,
        String arrivalTime,
        String assignedDoctor) {
}
