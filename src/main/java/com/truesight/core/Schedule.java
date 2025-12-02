package com.truesight.core;

import java.time.DayOfWeek;
import java.time.LocalTime;

/**
 * Represents a user's work schedule for a specific day
 */
public class Schedule {
    private int id;
    private int userId;
    private DayOfWeek dayOfWeek;
    private LocalTime amStart;
    private LocalTime amEnd;
    private LocalTime pmStart;
    private LocalTime pmEnd;
    private boolean isActive;
    
    public Schedule(DayOfWeek dayOfWeek, LocalTime amStart, LocalTime amEnd, LocalTime pmStart, LocalTime pmEnd) {
        this.dayOfWeek = dayOfWeek;
        this.amStart = amStart;
        this.amEnd = amEnd;
        this.pmStart = pmStart;
        this.pmEnd = pmEnd;
        this.isActive = true;
    }
    
    // Constructor used by ScheduleService when loading from database
    public Schedule(int userId, DayOfWeek dayOfWeek, LocalTime amStart, LocalTime amEnd, LocalTime pmStart, LocalTime pmEnd) {
        this.userId = userId;
        this.dayOfWeek = dayOfWeek;
        this.amStart = amStart;
        this.amEnd = amEnd;
        this.pmStart = pmStart;
        this.pmEnd = pmEnd;
        this.isActive = true;
    }
    
    // Getters and Setters
    public int getId() { return id; }
    public void setId(int id) { this.id = id; }
    
    public int getUserId() { return userId; }
    public void setUserId(int userId) { this.userId = userId; }
    
    public DayOfWeek getDayOfWeek() { return dayOfWeek; }
    public void setDayOfWeek(DayOfWeek dayOfWeek) { this.dayOfWeek = dayOfWeek; }
    
    public LocalTime getAmStart() { return amStart; }
    public void setAmStart(LocalTime amStart) { this.amStart = amStart; }
    
    public LocalTime getAmEnd() { return amEnd; }
    public void setAmEnd(LocalTime amEnd) { this.amEnd = amEnd; }
    
    public LocalTime getPmStart() { return pmStart; }
    public void setPmStart(LocalTime pmStart) { this.pmStart = pmStart; }
    
    public LocalTime getPmEnd() { return pmEnd; }
    public void setPmEnd(LocalTime pmEnd) { this.pmEnd = pmEnd; }
    
    public boolean isActive() { return isActive; }
    public void setActive(boolean active) { isActive = active; }
    
    /**
     * Check if a time falls within expected arrival window (with tolerance)
     */
    public boolean isValidArrivalTime(LocalTime time, boolean isAM) {
        if (time == null) return false;
        
        LocalTime expected = isAM ? amStart : pmStart;
        if (expected == null) return false;
        
        // Allow 30 minutes early, 2 hours late
        LocalTime earliest = expected.minusMinutes(30);
        LocalTime latest = expected.plusHours(2);
        
        return !time.isBefore(earliest) && !time.isAfter(latest);
    }
    
    /**
     * Check if a time falls within expected departure window (with tolerance)
     */
    public boolean isValidDepartureTime(LocalTime time, boolean isAM) {
        if (time == null) return false;
        
        LocalTime expected = isAM ? amEnd : pmEnd;
        if (expected == null) return false;
        
        // Allow departure 2 hours early to 2 hours late
        LocalTime earliest = expected.minusHours(2);
        LocalTime latest = expected.plusHours(2);
        
        return !time.isBefore(earliest) && !time.isAfter(latest);
    }
    
    @Override
    public String toString() {
        StringBuilder sb = new StringBuilder();
        sb.append(dayOfWeek.toString());
        if (amStart != null && amEnd != null) {
            sb.append(" AM: ").append(amStart).append(" - ").append(amEnd);
        }
        if (pmStart != null && pmEnd != null) {
            sb.append(" PM: ").append(pmStart).append(" - ").append(pmEnd);
        }
        return sb.toString();
    }
}
