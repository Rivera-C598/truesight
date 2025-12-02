package com.truesight.core;

import java.time.Duration;
import java.time.LocalTime;

public class TimeCalculator {

    public static double calculateHours(LocalTime timeIn, LocalTime timeOut) {
        if (timeIn == null || timeOut == null) {
            return 0.0;
        }
        Duration duration = Duration.between(timeIn, timeOut);
        long minutes = duration.toMinutes();
        return minutes / 60.0;
    }

    public static double calculateTotalHours(LocalTime amIn, LocalTime amOut, LocalTime pmIn, LocalTime pmOut) {
        double amHours = calculateHours(amIn, amOut);
        double pmHours = calculateHours(pmIn, pmOut);
        return amHours + pmHours;
    }
    
    /**
     * Calculate hours but constrain to scheduled time periods
     * Only counts time between scheduled start and end times
     */
    public static double calculateHoursWithSchedule(LocalTime actualIn, LocalTime actualOut, 
                                                     LocalTime scheduledStart, LocalTime scheduledEnd) {
        if (actualIn == null || actualOut == null || scheduledStart == null || scheduledEnd == null) {
            return 0.0;
        }
        
        // Constrain actual times to scheduled boundaries
        LocalTime effectiveIn = actualIn.isBefore(scheduledStart) ? scheduledStart : actualIn;
        LocalTime effectiveOut = actualOut.isAfter(scheduledEnd) ? scheduledEnd : actualOut;
        
        // If effective times are invalid (e.g., arrived after scheduled end), return 0
        if (!effectiveIn.isBefore(effectiveOut)) {
            return 0.0;
        }
        
        return calculateHours(effectiveIn, effectiveOut);
    }
    
    /**
     * Calculate total hours with schedule constraints for AM and PM periods
     */
    public static double calculateTotalHoursWithSchedule(LocalTime amIn, LocalTime amOut, LocalTime pmIn, LocalTime pmOut,
                                                          LocalTime amSchedStart, LocalTime amSchedEnd,
                                                          LocalTime pmSchedStart, LocalTime pmSchedEnd) {
        double amHours = calculateHoursWithSchedule(amIn, amOut, amSchedStart, amSchedEnd);
        double pmHours = calculateHoursWithSchedule(pmIn, pmOut, pmSchedStart, pmSchedEnd);
        return amHours + pmHours;
    }
    
    // Helper to parse time strings like "07:38:10"
    public static LocalTime parseTime(String timeStr) {
        try {
            return LocalTime.parse(timeStr);
        } catch (Exception e) {
            return null;
        }
    }
}
