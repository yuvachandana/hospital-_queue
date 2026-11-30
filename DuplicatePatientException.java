package com.hospital.queue.exception;

/** A patient with this ID is already registered (HTTP 409). */
public class DuplicatePatientException extends RuntimeException {
    public DuplicatePatientException(String id) {
        super("A patient with ID '" + id + "' is already registered. Patient IDs must be unique.");
    }
}
