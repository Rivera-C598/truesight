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
        // Extract month and year from first record
        if (records.isEmpty()) {
            System.err.println("❌ Cannot save: records list is empty!");
            return;
        }
        
        LocalDate firstDate = records.get(0).getDate();
        int month = firstDate.getMonthValue();
        int year = firstDate.getYear();
        
        System.out.println("\n════════════════════════════════════════");
        System.out.println("💾 STARTING DATABASE SAVE");
        System.out.println("════════════════════════════════════════");
        System.out.println("📊 Records to save: " + records.size());
        System.out.println("👤 User ID: " + userId);
        System.out.println("📝 DTR Name: " + dtrName);
        System.out.println("📅 Month/Year: " + month + "/" + year);
        System.out.println("════════════════════════════════════════\n");
        
        // 1. Save to Database with DTR metadata
        try (Connection conn = DriverManager.getConnection(DB_URL, DB_USER, DB_PASS)) {
            System.out.println("✅ Database connection established");
            conn.setAutoCommit(false); // Start transaction
            System.out.println("🔄 Transaction started (autocommit=false)");
            
            try {
                // Insert or get DTR metadata
                System.out.println("\n📝 Step 1: Creating DTR metadata...");
                String metaSql = "INSERT INTO dtr_metadata (user_id, dtr_name, month, year) VALUES (?, ?, ?, ?) " +
                                 "ON DUPLICATE KEY UPDATE id=LAST_INSERT_ID(id)";
                PreparedStatement metaStmt = conn.prepareStatement(metaSql, PreparedStatement.RETURN_GENERATED_KEYS);
                metaStmt.setInt(1, userId);
                metaStmt.setString(2, dtrName);
                metaStmt.setInt(3, month);
                metaStmt.setInt(4, year);
                
                System.out.println("   SQL: " + metaSql);
                System.out.println("   Params: userId=" + userId + ", dtrName=" + dtrName + ", month=" + month + ", year=" + year);
                
                int metaRows = metaStmt.executeUpdate();
                System.out.println("   ✅ Metadata insert: " + metaRows + " row(s) affected");
                
                // Get the DTR ID
                ResultSet rs = metaStmt.getGeneratedKeys();
                int dtrId = -1;
                if (rs.next()) {
                    dtrId = rs.getInt(1);
                    System.out.println("   🔑 DTR ID generated: " + dtrId);
                } else {
                    throw new SQLException("Failed to get DTR ID from database");
                }
                
                // Delete old records for this DTR (handle re-uploads)
                System.out.println("\n🗑️  Step 2: Deleting old records for DTR ID " + dtrId + "...");
                String deleteSql = "DELETE FROM attendance_records WHERE dtr_id = ?";
                PreparedStatement deleteStmt = conn.prepareStatement(deleteSql);
                deleteStmt.setInt(1, dtrId);
                int deletedRows = deleteStmt.executeUpdate();
                if (deletedRows > 0) {
                    System.out.println("   ✅ Deleted " + deletedRows + " old records");
                } else {
                    System.out.println("   ℹ️  No old records to delete (first upload)");
                }
                
                // Insert attendance records with dtr_id
                System.out.println("\n📥 Step 3: Inserting " + records.size() + " attendance records...");
                String sql = "INSERT INTO attendance_records (user_id, date, am_in, am_out, pm_in, pm_out, dtr_id) " +
                             "VALUES (?, ?, ?, ?, ?, ?, ?)";
                PreparedStatement stmt = conn.prepareStatement(sql);

                int batchCount = 0;
                for (AttendanceRecord record : records) {
                    stmt.setInt(1, userId);
                    stmt.setDate(2, Date.valueOf(record.getDate()));
                    stmt.setTime(3, record.getAmArrival() != null ? Time.valueOf(record.getAmArrival()) : null);
                    stmt.setTime(4, record.getAmDeparture() != null ? Time.valueOf(record.getAmDeparture()) : null);
                    stmt.setTime(5, record.getPmArrival() != null ? Time.valueOf(record.getPmArrival()) : null);
                    stmt.setTime(6, record.getPmDeparture() != null ? Time.valueOf(record.getPmDeparture()) : null);
                    stmt.setInt(7, dtrId);
                    stmt.addBatch();
                    batchCount++;
                    
                    // Log first few records
                    if (batchCount <= 3) {
                        System.out.println("   📋 Record " + batchCount + ": " + record.getDate() + 
                                         " | AM(" + record.getAmArrival() + "-" + record.getAmDeparture() + ")" +
                                         " | PM(" + record.getPmArrival() + "-" + record.getPmDeparture() + ")");
                    }
                }
                
                if (batchCount > 3) {
                    System.out.println("   ... (" + (batchCount - 3) + " more records)");
                }
                
                System.out.println("\n🚀 Executing batch insert...");
                int[] results = stmt.executeBatch();
                System.out.println("   ✅ Batch executed: " + results.length + " records inserted");
                
                System.out.println("\n💾 Committing transaction...");
                conn.commit(); // Commit transaction
                
                System.out.println("\n════════════════════════════════════════");
                System.out.println("✅ DATABASE SAVE SUCCESSFUL!");
                System.out.println("════════════════════════════════════════");
                System.out.println("🔑 DTR ID: " + dtrId);
                System.out.println("📊 Records saved: " + results.length);
                System.out.println("════════════════════════════════════════\n");
                
            } catch (SQLException e) {
                System.err.println("\n❌ SQL ERROR during save!");
                System.err.println("Error message: " + e.getMessage());
                System.err.println("SQL State: " + e.getSQLState());
                System.err.println("Error Code: " + e.getErrorCode());
                conn.rollback(); // Rollback on error
                System.err.println("🔄 Transaction rolled back\n");
                throw e;
            }
        } catch (SQLException e) {
            System.err.println("\n════════════════════════════════════════");
            System.err.println("❌ DATABASE CONNECTION ERROR!");
            System.err.println("════════════════════════════════════════");
            System.err.println("Error: " + e.getMessage());
            System.err.println("\n🔍 Troubleshooting checklist:");
            System.err.println("   ❓ Is MySQL running?");
            System.err.println("   ❓ Does 'dtr_metadata' table exist? (run RUN_THIS_IN_MYSQL.sql)");
            System.err.println("   ❓ Does 'attendance_records' have 'dtr_id' column?");
            System.err.println("   ❓ Does foreign key constraint exist?");
            System.err.println("════════════════════════════════════════\n");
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
     * Get list of saved DTR names for a user from database
     */
    public List<String> getSavedDTRs(int userId) {
        List<String> dtrNames = new ArrayList<>();
        
        try (Connection conn = DriverManager.getConnection(DB_URL, DB_USER, DB_PASS)) {
            String sql = "SELECT dtr_name, month, year, created_at FROM dtr_metadata " +
                         "WHERE user_id = ? ORDER BY created_at DESC";
            PreparedStatement stmt = conn.prepareStatement(sql);
            stmt.setInt(1, userId);
            ResultSet rs = stmt.executeQuery();

            while (rs.next()) {
                String dtrName = rs.getString("dtr_name");
                int month = rs.getInt("month");
                int year = rs.getInt("year");
                // Format: "dtrname (Month Year)"
                String displayName = dtrName + " (" + getMonthName(month) + " " + year + ")";
                dtrNames.add(dtrName); // Store just the name for lookup
            }
            
            System.out.println("📋 Found " + dtrNames.size() + " saved DTRs in database");
        } catch (SQLException e) {
            System.err.println("⚠️ Database error, falling back to file system");
            e.printStackTrace();
            
            // Fallback to file system if database fails or table doesn't exist yet
            String appDataPath = System.getProperty("user.home") + File.separator + "TrueSight" + 
                               File.separator + "SavedDTRs" + File.separator + "User_" + userId;
            File folder = new File(appDataPath);
            
            if (folder.exists() && folder.isDirectory()) {
                File[] files = folder.listFiles((dir, name) -> name.endsWith(".txt"));
                if (files != null) {
                    for (File file : files) {
                        dtrNames.add(file.getName().replace(".txt", ""));
                    }
                }
            }
        }
        return dtrNames;
    }
    
    private String getMonthName(int month) {
        String[] months = {"Jan", "Feb", "Mar", "Apr", "May", "Jun", 
                          "Jul", "Aug", "Sep", "Oct", "Nov", "Dec"};
        return months[month - 1];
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
    
    /**
     * Get attendance records for a specific DTR by name
     */
    /**
     * Get DTR metadata (month, year) for a saved DTR
     */
    public DTRMetadata getDTRMetadata(int userId, String dtrName) {
        try (Connection conn = DriverManager.getConnection(DB_URL, DB_USER, DB_PASS)) {
            String sql = "SELECT month, year FROM dtr_metadata WHERE user_id = ? AND dtr_name = ?";
            PreparedStatement stmt = conn.prepareStatement(sql);
            stmt.setInt(1, userId);
            stmt.setString(2, dtrName);
            ResultSet rs = stmt.executeQuery();
            
            if (rs.next()) {
                return new DTRMetadata(dtrName, rs.getInt("month"), rs.getInt("year"));
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return null;
    }
    
    public List<AttendanceRecord> getRecordsByDTR(int userId, String dtrName) {
        List<AttendanceRecord> records = new ArrayList<>();
        try (Connection conn = DriverManager.getConnection(DB_URL, DB_USER, DB_PASS)) {
            String sql = "SELECT ar.* FROM attendance_records ar " +
                         "JOIN dtr_metadata dm ON ar.dtr_id = dm.id " +
                         "WHERE dm.user_id = ? AND dm.dtr_name = ? " +
                         "ORDER BY ar.date ASC";
            PreparedStatement stmt = conn.prepareStatement(sql);
            stmt.setInt(1, userId);
            stmt.setString(2, dtrName);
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
            System.out.println("✅ Loaded " + records.size() + " records for DTR: " + dtrName);
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return records;
    }
    
    /**
     * Inner class to hold DTR metadata
     */
    public static class DTRMetadata {
        public final String dtrName;
        public final int month;
        public final int year;
        
        public DTRMetadata(String dtrName, int month, int year) {
            this.dtrName = dtrName;
            this.month = month;
            this.year = year;
        }
    }
}
