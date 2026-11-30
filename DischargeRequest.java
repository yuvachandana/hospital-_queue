package com.hospital.queue.dto;

/** Optional JSON body of POST /api/patients/{id}/discharge. */
public record DischargeRequest(String treatmentNotes, String assignedDoctor) {
}
