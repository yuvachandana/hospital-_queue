package com.hospital.queue.exception;

/** No patient exists with the requested ID (HTTP 404). */
public class PatientNotFoundException extends RuntimeException {
    public PatientNotFoundException(String id) {
        super("Patient '" + id + "' was not found.");
    }
}
