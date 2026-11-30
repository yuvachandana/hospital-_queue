package com.hospital.queue.exception;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

/** One or more input fields are invalid (HTTP 400). Holds field -> message. */
public class ValidationException extends RuntimeException {

    private final Map<String, String> errors;

    public ValidationException(Map<String, String> errors) {
        super("Validation failed: " + String.join("; ", errors.values()));
        this.errors = Collections.unmodifiableMap(new LinkedHashMap<>(errors));
    }

    public ValidationException(String field, String message) {
        this(Map.of(field, message));
    }

    public Map<String, String> getErrors() {
        return errors;
    }
}
