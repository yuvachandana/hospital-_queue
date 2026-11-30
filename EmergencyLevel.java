package com.hospital.queue.model;

/**
 * Triage level of a patient.
 * A LOWER priority number means HIGHER medical urgency (1 = most urgent).
 * The Min-Heap uses this number as its primary ordering key.
 */
public enum EmergencyLevel {
    CRITICAL(1, "Critical"),
    EMERGENCY(2, "Emergency"),
    URGENT(3, "Urgent"),
    SEMI_URGENT(4, "Semi-Urgent"),
    NORMAL(5, "Normal");

    private final int priority;
    private final String label;

    EmergencyLevel(int priority, String label) {
        this.priority = priority;
        this.label = label;
    }

    public int getPriority() {
        return priority;
    }

    public String getLabel() {
        return label;
    }

    /**
     * Forgiving parser: accepts "critical", "Semi-Urgent", "semi urgent", "SEMI_URGENT".
     * Returns null when the text is not a valid level.
     */
    public static EmergencyLevel parse(String text) {
        if (text == null || text.isBlank()) {
            return null;
        }
        String normalized = text.trim().toUpperCase().replace('-', '_').replace(' ', '_');
        try {
            return EmergencyLevel.valueOf(normalized);
        } catch (IllegalArgumentException ex) {
            return null;
        }
    }
}
