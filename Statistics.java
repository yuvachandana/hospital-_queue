package com.hospital.queue.dto;

import java.util.Map;

/** Numbers shown on the dashboard and statistics page. */
public record Statistics(
        int totalPatients,
        int waiting,
        int inTreatment,
        int completed,
        int criticalWaiting,
        int emergencyWaiting,
        Map<String, Integer> byLevelAll,
        Map<String, Integer> byLevelWaiting,
        double averageWaitMinutesTreated,
        double averageCurrentWaitMinutes,
        double longestCurrentWaitMinutes,
        double averageTreatmentMinutes,
        int heapSize) {
}
