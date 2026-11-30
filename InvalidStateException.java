package com.hospital.queue.exception;

/** The action is not allowed for the patient's current status (HTTP 409). */
public class InvalidStateException extends RuntimeException {
    public InvalidStateException(String message) {
        super(message);
    }
}
