package com.hospital.queue.model;

import java.time.Duration;
import java.time.LocalDateTime;

/**
 * A patient record. One object is shared by the HashMap (lookup by ID)
 * and the Heap (ordering by priority), so there is no duplicated data.
 */
public class Patient {

    private final String id;
    private String name;
    private int age;
    private String gender;
    private String phone;
    private EmergencyLevel emergencyLevel;
    private String symptoms;
    private final LocalDateTime arrivalTime;
    private String assignedDoctor;
    private PatientStatus status = PatientStatus.WAITING;
    private LocalDateTime treatmentStartTime;
    private LocalDateTime dischargeTime;
    private String treatmentNotes;

    /**
     * Strictly increasing registration number. It is the LAST tie-breaker in the heap
     * comparison, which guarantees a deterministic FIFO order even if two patients have
     * exactly the same priority and arrival time.
     */
    private final long sequence;

    public Patient(String id, String name, int age, String gender, String phone,
                   EmergencyLevel emergencyLevel, String symptoms,
                   LocalDateTime arrivalTime, String assignedDoctor, long sequence) {
        this.id = id;
        this.name = name;
        this.age = age;
        this.gender = gender;
        this.phone = phone;
        this.emergencyLevel = emergencyLevel;
        this.symptoms = symptoms;
        this.arrivalTime = arrivalTime;
        this.assignedDoctor = assignedDoctor;
        this.sequence = sequence;
    }

    // ---------- derived values (included in the JSON automatically) ----------

    /** Numeric priority 1..5 (lower = more urgent). */
    public int getPriority() {
        return emergencyLevel.getPriority();
    }

    public String getEmergencyLabel() {
        return emergencyLevel.getLabel();
    }

    public String getStatusLabel() {
        return status.getLabel();
    }

    /**
     * Seconds the patient waited. While WAITING it keeps growing; once treatment starts
     * it is frozen at (treatmentStart - arrival).
     */
    public long getWaitingSeconds() {
        LocalDateTime end = treatmentStartTime != null ? treatmentStartTime : LocalDateTime.now();
        return Math.max(0, Duration.between(arrivalTime, end).getSeconds());
    }

    /** Seconds spent in treatment (null until treatment starts). */
    public Long getTreatmentSeconds() {
        if (treatmentStartTime == null) {
            return null;
        }
        LocalDateTime end = dischargeTime != null ? dischargeTime : LocalDateTime.now();
        return Math.max(0, Duration.between(treatmentStartTime, end).getSeconds());
    }

    // ---------- plain getters / setters ----------

    public String getId() { return id; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public int getAge() { return age; }
    public void setAge(int age) { this.age = age; }
    public String getGender() { return gender; }
    public void setGender(String gender) { this.gender = gender; }
    public String getPhone() { return phone; }
    public void setPhone(String phone) { this.phone = phone; }
    public EmergencyLevel getEmergencyLevel() { return emergencyLevel; }
    public void setEmergencyLevel(EmergencyLevel emergencyLevel) { this.emergencyLevel = emergencyLevel; }
    public String getSymptoms() { return symptoms; }
    public void setSymptoms(String symptoms) { this.symptoms = symptoms; }
    public LocalDateTime getArrivalTime() { return arrivalTime; }
    public String getAssignedDoctor() { return assignedDoctor; }
    public void setAssignedDoctor(String assignedDoctor) { this.assignedDoctor = assignedDoctor; }
    public PatientStatus getStatus() { return status; }
    public void setStatus(PatientStatus status) { this.status = status; }
    public LocalDateTime getTreatmentStartTime() { return treatmentStartTime; }
    public void setTreatmentStartTime(LocalDateTime treatmentStartTime) { this.treatmentStartTime = treatmentStartTime; }
    public LocalDateTime getDischargeTime() { return dischargeTime; }
    public void setDischargeTime(LocalDateTime dischargeTime) { this.dischargeTime = dischargeTime; }
    public String getTreatmentNotes() { return treatmentNotes; }
    public void setTreatmentNotes(String treatmentNotes) { this.treatmentNotes = treatmentNotes; }
    public long getSequence() { return sequence; }

    @Override
    public String toString() {
        return id + "(" + emergencyLevel + ")";
    }
}
