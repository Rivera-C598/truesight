package com.truesight.core;

import java.sql.*;
import java.time.DayOfWeek;
import java.time.LocalTime;
import java.util.*;

/**
 * Manages user schedules with database persistence
 */
public class ScheduleService {
    private static final String DB_URL = "jdbc:mysql://localhost:3306/truesight";
    private static final String DB_USER = "root";
    private static final String DB_PASS = "";
    
    // In-memory cache for performance
    private static Map<Integer, Map<DayOfWeek, Schedule>> cache = new HashMap<>();
    
    /**
     * Save or update a schedule for a user (persists to database)
     */
    public void saveSchedule(int userId, Schedule schedule) {
        schedule.setUserId(userId);
        
        try (Connection conn = DriverManager.getConnection(DB_URL, DB_USER, DB_PASS)) {
            // Check if schedule exists
            String checkSql = "SELECT id FROM schedules WHERE user_id = ? AND day_of_week = ?";
            PreparedStatement checkStmt = conn.prepareStatement(checkSql);
            checkStmt.setInt(1, userId);
            checkStmt.setString(2, schedule.getDayOfWeek().toString());
            ResultSet rs = checkStmt.executeQuery();
            
            if (rs.next()) {
                // Update existing
                String updateSql = "UPDATE schedules SET am_start = ?, am_end = ?, pm_start = ?, pm_end = ?, is_active = ? WHERE user_id = ? AND day_of_week = ?";
                PreparedStatement updateStmt = conn.prepareStatement(updateSql);
                updateStmt.setTime(1, schedule.getAmStart() != null ? Time.valueOf(schedule.getAmStart()) : null);
                updateStmt.setTime(2, schedule.getAmEnd() != null ? Time.valueOf(schedule.getAmEnd()) : null);
                updateStmt.setTime(3, schedule.getPmStart() != null ? Time.valueOf(schedule.getPmStart()) : null);
                updateStmt.setTime(4, schedule.getPmEnd() != null ? Time.valueOf(schedule.getPmEnd()) : null);
                updateStmt.setBoolean(5, schedule.isActive());
                updateStmt.setInt(6, userId);
                updateStmt.setString(7, schedule.getDayOfWeek().toString());
                updateStmt.executeUpdate();
                System.out.println("💾 Updated schedule in database");
            } else {
                // Insert new
                String insertSql = "INSERT INTO schedules (user_id, day_of_week, am_start, am_end, pm_start, pm_end, is_active) VALUES (?, ?, ?, ?, ?, ?, ?)";
                PreparedStatement insertStmt = conn.prepareStatement(insertSql);
                insertStmt.setInt(1, userId);
                insertStmt.setString(2, schedule.getDayOfWeek().toString());
                insertStmt.setTime(3, schedule.getAmStart() != null ? Time.valueOf(schedule.getAmStart()) : null);
                insertStmt.setTime(4, schedule.getAmEnd() != null ? Time.valueOf(schedule.getAmEnd()) : null);
                insertStmt.setTime(5, schedule.getPmStart() != null ? Time.valueOf(schedule.getPmStart()) : null);
                insertStmt.setTime(6, schedule.getPmEnd() != null ? Time.valueOf(schedule.getPmEnd()) : null);
                insertStmt.setBoolean(7, schedule.isActive());
                insertStmt.executeUpdate();
                System.out.println("💾 Inserted new schedule to database");
            }
            
            // Update cache
            cache.putIfAbsent(userId, new HashMap<>());
            cache.get(userId).put(schedule.getDayOfWeek(), schedule);
            
            System.out.println("✅ Saved schedule for user " + userId + ": " + schedule);
            
        } catch (SQLException e) {
            System.err.println("❌ Failed to save schedule to database: " + e.getMessage());
            e.printStackTrace();
        }
    }
    
    /**
     * Get schedule for a specific day (loads from database if not cached)
     */
    public Schedule getSchedule(int userId, DayOfWeek day) {
        // Check cache first
        if (cache.containsKey(userId) && cache.get(userId).containsKey(day)) {
            return cache.get(userId).get(day);
        }
        
        // Load from database
        try (Connection conn = DriverManager.getConnection(DB_URL, DB_USER, DB_PASS)) {
            String sql = "SELECT * FROM schedules WHERE user_id = ? AND day_of_week = ?";
            PreparedStatement stmt = conn.prepareStatement(sql);
            stmt.setInt(1, userId);
            stmt.setString(2, day.toString());
            ResultSet rs = stmt.executeQuery();
            
            if (rs.next()) {
                LocalTime amStart = rs.getTime("am_start") != null ? rs.getTime("am_start").toLocalTime() : null;
                LocalTime amEnd = rs.getTime("am_end") != null ? rs.getTime("am_end").toLocalTime() : null;
                LocalTime pmStart = rs.getTime("pm_start") != null ? rs.getTime("pm_start").toLocalTime() : null;
                LocalTime pmEnd = rs.getTime("pm_end") != null ? rs.getTime("pm_end").toLocalTime() : null;
                
                Schedule schedule = new Schedule(userId, day, amStart, amEnd, pmStart, pmEnd);
                schedule.setId(rs.getInt("id"));
                schedule.setActive(rs.getBoolean("is_active"));
                
                // Cache it
                cache.putIfAbsent(userId, new HashMap<>());
                cache.get(userId).put(day, schedule);
                
                return schedule;
            }
        } catch (SQLException e) {
            System.err.println("❌ Failed to load schedule from database: " + e.getMessage());
        }
        
        return null;
    }
    
    /**
     * Get all schedules for a user (loads from database)
     */
    public Map<DayOfWeek, Schedule> getAllSchedules(int userId) {
        Map<DayOfWeek, Schedule> schedules = new HashMap<>();
        
        try (Connection conn = DriverManager.getConnection(DB_URL, DB_USER, DB_PASS)) {
            String sql = "SELECT * FROM schedules WHERE user_id = ?";
            PreparedStatement stmt = conn.prepareStatement(sql);
            stmt.setInt(1, userId);
            ResultSet rs = stmt.executeQuery();
            
            while (rs.next()) {
                DayOfWeek day = DayOfWeek.valueOf(rs.getString("day_of_week"));
                LocalTime amStart = rs.getTime("am_start") != null ? rs.getTime("am_start").toLocalTime() : null;
                LocalTime amEnd = rs.getTime("am_end") != null ? rs.getTime("am_end").toLocalTime() : null;
                LocalTime pmStart = rs.getTime("pm_start") != null ? rs.getTime("pm_start").toLocalTime() : null;
                LocalTime pmEnd = rs.getTime("pm_end") != null ? rs.getTime("pm_end").toLocalTime() : null;
                
                Schedule schedule = new Schedule(userId, day, amStart, amEnd, pmStart, pmEnd);
                schedule.setId(rs.getInt("id"));
                schedule.setActive(rs.getBoolean("is_active"));
                schedules.put(day, schedule);
            }
            
            // Update cache
            cache.put(userId, schedules);
            
        } catch (SQLException e) {
            System.err.println("❌ Failed to load schedules from database: " + e.getMessage());
        }
        
        return schedules;
    }
    
    /**
     * Delete a schedule (from database and cache)
     */
    public void deleteSchedule(int userId, DayOfWeek day) {
        try (Connection conn = DriverManager.getConnection(DB_URL, DB_USER, DB_PASS)) {
            String sql = "DELETE FROM schedules WHERE user_id = ? AND day_of_week = ?";
            PreparedStatement stmt = conn.prepareStatement(sql);
            stmt.setInt(1, userId);
            stmt.setString(2, day.toString());
            stmt.executeUpdate();
            
            // Remove from cache
            if (cache.containsKey(userId)) {
                cache.get(userId).remove(day);
            }
            
            System.out.println("🗑️ Deleted schedule from database for user " + userId + ", day " + day);
            
        } catch (SQLException e) {
            System.err.println("❌ Failed to delete schedule: " + e.getMessage());
        }
    }
    
    /**
     * Clear all schedules for a user
     */
    public void clearAllSchedules(int userId) {
        try (Connection conn = DriverManager.getConnection(DB_URL, DB_USER, DB_PASS)) {
            String sql = "DELETE FROM schedules WHERE user_id = ?";
            PreparedStatement stmt = conn.prepareStatement(sql);
            stmt.setInt(1, userId);
            stmt.executeUpdate();
            
            // Clear cache
            cache.remove(userId);
            
            System.out.println("🗑️ Cleared all schedules for user " + userId);
            
        } catch (SQLException e) {
            System.err.println("❌ Failed to clear schedules: " + e.getMessage());
        }
    }
}
