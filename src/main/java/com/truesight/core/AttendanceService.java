package com.truesight.core;

import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.io.PrintWriter;
import java.sql.*;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

public class AttendanceService {
    private static final String DB_URL = "jdbc:mysql://localhost:3306/truesight";
    private static final String DB_USER = "root";
    private static final String DB_PASS = "";

    public void saveRecords(int userId, List<AttendanceRecord> records, String dtrName) {
        // 1. Save to Database
        try (Connection conn = DriverManager.getConnection(DB_URL, DB_USER, DB_PASS)) {
            String sql = "INSERT INTO attendance_records (user_id, date, am_in, am_out, pm_in, pm_out) VALUES (?, ?, ?, ?, ?, ?)";
            PreparedStatement stmt = conn.prepareStatement(sql);

            for (AttendanceRecord record : records) {
                stmt.setInt(1, userId);
                stmt.setDate(2, Date.valueOf(record.getDate()));
                stmt.setTime(3, record.getAmArrival() != null ? Time.valueOf(record.getAmArrival()) : null);
                stmt.setTime(4, record.getAmDeparture() != null ? Time.valueOf(record.getAmDeparture()) : null);
                stmt.setTime(5, record.getPmArrival() != null ? Time.valueOf(record.getPmArrival()) : null);
                stmt.setTime(6, record.getPmDeparture() != null ? Time.valueOf(record.getPmDeparture()) : null);
                stmt.addBatch();
            }
            stmt.executeBatch();
        } catch (SQLException e) {
            e.printStackTrace();
        }

        // 2. Save to File (User Folder)
        saveToFile(userId, records, dtrName);
    }

    private void saveToFile(int userId, List<AttendanceRecord> records, String dtrName) {
        // Save in user's AppData folder for Windows or home directory for others
        String appDataPath = System.getProperty("user.home") + File.separator + "TrueSight" + File.separator + "SavedDTRs" + File.separator + "User_" + userId;
        File folder = new File(appDataPath);
        if (!folder.exists()) {
            folder.mkdirs();
        }

        String filename = dtrName + ".txt";
        File file = new File(folder, filename);

        try (PrintWriter out = new PrintWriter(new FileWriter(file))) {
            out.println("=== DTR: " + dtrName + " ===");
            out.println("Saved: " + LocalDate.now().toString());
            out.println();
            out.println("Date | AM Arrival | AM Departure | PM Arrival | PM Departure");
            out.println("=".repeat(80));
            for (AttendanceRecord record : records) {
                out.printf("%s | %10s | %12s | %10s | %12s%n",
                        record.getDate(),
                        record.getAmArrival() != null ? record.getAmArrival() : "--:--:--",
                        record.getAmDeparture() != null ? record.getAmDeparture() : "--:--:--",
                        record.getPmArrival() != null ? record.getPmArrival() : "--:--:--",
                        record.getPmDeparture() != null ? record.getPmDeparture() : "--:--:--");
            }
            System.out.println("Saved DTR to " + file.getAbsolutePath());
        } catch (IOException e) {
            e.printStackTrace();
        }
    }
    
    /**
     * Get list of saved DTR files for a user
     */
    public List<String> getSavedDTRs(int userId) {
        List<String> dtrNames = new ArrayList<>();
        String appDataPath = System.getProperty("user.home") + File.separator + "TrueSight" + File.separator + "SavedDTRs" + File.separator + "User_" + userId;
        File folder = new File(appDataPath);
        
        if (folder.exists() && folder.isDirectory()) {
            File[] files = folder.listFiles((dir, name) -> name.endsWith(".txt"));
            if (files != null) {
                for (File file : files) {
                    dtrNames.add(file.getName().replace(".txt", ""));
                }
            }
        }
        return dtrNames;
    }
    
    /**
     * Get path to saved DTR folder for a user
     */
    public String getDTRFolderPath(int userId) {
        return System.getProperty("user.home") + File.separator + "TrueSight" + File.separator + "SavedDTRs" + File.separator + "User_" + userId;
    }
    
    /**
     * Get full file path for a specific DTR
     */
    public String getDTRFilePath(int userId, String dtrName) {
        String appDataPath = System.getProperty("user.home") + File.separator + "TrueSight" + File.separator + "SavedDTRs" + File.separator + "User_" + userId;
        return appDataPath + File.separator + dtrName + ".txt";
    }
    
    /**
     * Load a saved DTR file and parse it back into AttendanceRecords
     * Can accept either just the DTR name or the full file path
     */
    public List<AttendanceRecord> loadDTRFromFile(int userId, String dtrNameOrPath) {
        List<AttendanceRecord> records = new ArrayList<>();
        
        File file;
        if (dtrNameOrPath.endsWith(".txt")) {
            // Full path provided
            file = new File(dtrNameOrPath);
        } else {
            // Just the name, construct path
            String appDataPath = System.getProperty("user.home") + File.separator + "TrueSight" + File.separator + "SavedDTRs" + File.separator + "User_" + userId;
            file = new File(appDataPath, dtrNameOrPath + ".txt");
        }
        
        if (!file.exists()) {
            System.err.println("DTR file not found: " + file.getAbsolutePath());
            return records;
        }
        
        try (java.io.BufferedReader reader = new java.io.BufferedReader(new java.io.FileReader(file))) {
            String line;
            boolean dataSection = false;
            
            while ((line = reader.readLine()) != null) {
                // Skip header lines until we hit the data separator
                if (line.contains("=".repeat(10))) { // Line with many equals signs
                    dataSection = true;
                    continue;
                }
                
                // Skip header and empty lines
                if (!dataSection || line.trim().isEmpty() || line.contains("DTR:") || 
                    line.contains("Saved:") || line.contains("Date |")) {
                    continue;
                }
                
                // Parse data lines: "Date | AM Arrival | AM Departure | PM Arrival | PM Departure"
                if (line.contains("|")) {
                    String[] parts = line.split("\\|");
                    if (parts.length >= 5) {
                        try {
                            // Trim all parts to remove extra spaces from printf formatting
                            LocalDate date = LocalDate.parse(parts[0].trim());
                            java.time.LocalTime amArrival = parseTimeFromFile(parts[1].trim());
                            java.time.LocalTime amDeparture = parseTimeFromFile(parts[2].trim());
                            java.time.LocalTime pmArrival = parseTimeFromFile(parts[3].trim());
                            java.time.LocalTime pmDeparture = parseTimeFromFile(parts[4].trim());
                            
                            records.add(new AttendanceRecord(date, amArrival, amDeparture, pmArrival, pmDeparture));
                        } catch (Exception e) {
                            System.err.println("Error parsing line: " + line);
                            e.printStackTrace();
                        }
                    }
                }
            }
            
            System.out.println("Loaded " + records.size() + " records from " + dtrNameOrPath);
        } catch (IOException e) {
            e.printStackTrace();
        }
        
        return records;
    }
    
    private java.time.LocalTime parseTimeFromFile(String timeStr) {
        if (timeStr == null || timeStr.trim().isEmpty() || timeStr.equals("--:--:--")) {
            return null;
        }
        try {
            return java.time.LocalTime.parse(timeStr.trim());
        } catch (Exception e) {
            return null;
        }
    }

    public List<AttendanceRecord> getRecords(int userId) {
        List<AttendanceRecord> records = new ArrayList<>();
        try (Connection conn = DriverManager.getConnection(DB_URL, DB_USER, DB_PASS)) {
            String sql = "SELECT * FROM attendance_records WHERE user_id = ? ORDER BY date DESC";
            PreparedStatement stmt = conn.prepareStatement(sql);
            stmt.setInt(1, userId);
            ResultSet rs = stmt.executeQuery();

            while (rs.next()) {
                records.add(new AttendanceRecord(
                    rs.getDate("date").toLocalDate(),
                    rs.getTime("am_in") != null ? rs.getTime("am_in").toLocalTime() : null,
                    rs.getTime("am_out") != null ? rs.getTime("am_out").toLocalTime() : null,
                    rs.getTime("pm_in") != null ? rs.getTime("pm_in").toLocalTime() : null,
                    rs.getTime("pm_out") != null ? rs.getTime("pm_out").toLocalTime() : null
                ));
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return records;
    }
}
