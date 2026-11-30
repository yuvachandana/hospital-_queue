package com.hospital.queue.exception;

/** The waiting queue has no patients (HTTP 409). */
public class EmptyQueueException extends RuntimeException {
    public EmptyQueueException() {
        super("The emergency queue is empty - there is no patient to treat.");
    }
}
