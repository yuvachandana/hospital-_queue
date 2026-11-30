package com.hospital.queue.dto;

import java.util.Map;

/** Uniform error body returned by every failing API call. */
public record ApiError(String timestamp, int status, String error, String message, Map<String, String> errors) {
}
