package com.hospital.queue.model;

/** Life-cycle of a patient: WAITING -> IN_TREATMENT -> COMPLETED. */
public enum PatientStatus {
    WAITING("Waiting"),
    IN_TREATMENT("In Treatment"),
    COMPLETED("Completed / Discharged");

    private final String label;

    PatientStatus(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }

    /** Returns null for unknown text. */
    public static PatientStatus parse(String text) {
        if (text == null || text.isBlank()) {
            return null;
        }
        try {
            return PatientStatus.valueOf(text.trim().toUpperCase().replace(' ', '_'));
        } catch (IllegalArgumentException ex) {
            return null;
        }
    }
}
