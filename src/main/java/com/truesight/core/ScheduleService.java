package com.truesight.core;

import java.time.DayOfWeek;
import java.util.*;

/**
 * Manages user schedules (in-memory for now, can be extended to database)
 */
public class ScheduleService {
    private static Map<Integer, Map<DayOfWeek, Schedule>> userSchedules = new HashMap<>();
    
    /**
     * Save or update a schedule for a user
     */
    public void saveSchedule(int userId, Schedule schedule) {
        userSchedules.putIfAbsent(userId, new HashMap<>());
        schedule.setUserId(userId);
        userSchedules.get(userId).put(schedule.getDayOfWeek(), schedule);
        System.out.println("Saved schedule for user " + userId + ": " + schedule);
    }
    
    /**
     * Get schedule for a specific day
     */
    public Schedule getSchedule(int userId, DayOfWeek day) {
        if (!userSchedules.containsKey(userId)) {
            return null;
        }
        return userSchedules.get(userId).get(day);
    }
    
    /**
     * Get all schedules for a user
     */
    public Map<DayOfWeek, Schedule> getAllSchedules(int userId) {
        return userSchedules.getOrDefault(userId, new HashMap<>());
    }
    
    /**
     * Delete a schedule
     */
    public void deleteSchedule(int userId, DayOfWeek day) {
        if (userSchedules.containsKey(userId)) {
            userSchedules.get(userId).remove(day);
        }
    }
    
    /**
     * Clear all schedules for a user
     */
    public void clearAllSchedules(int userId) {
        userSchedules.remove(userId);
    }
}
