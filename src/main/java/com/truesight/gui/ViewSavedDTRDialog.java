package com.truesight.gui;

import com.truesight.core.AttendanceRecord;
import com.truesight.core.AttendanceService;
import com.truesight.core.Schedule;
import com.truesight.core.ScheduleService;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.io.File;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Dialog to view saved DTR files with extracted data in a table
 */
public class ViewSavedDTRDialog extends JDialog {
    
    private JTable table;
    private DefaultTableModel tableModel;
    private AttendanceService attendanceService;
    private ScheduleService scheduleService;
    private int userId;
    private String dtrFilePath;
    private Map<DayOfWeek, Schedule> userSchedule;
    
    private static final DateTimeFormatter DATE_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd (EEE)");
    private static final DateTimeFormatter TIME_FORMATTER = DateTimeFormatter.ofPattern("HH:mm:ss");
    
    public ViewSavedDTRDialog(Frame owner, int userId, String dtrFilePath) {
        super(owner, "View DTR", true);
        this.userId = userId;
        this.dtrFilePath = dtrFilePath;
        this.attendanceService = new AttendanceService();
        this.scheduleService = new ScheduleService();
        this.userSchedule = loadUserSchedule();
        
        setSize(1000, 700);
        setLocationRelativeTo(owner);
        setLayout(new BorderLayout());
        getContentPane().setBackground(Theme.BACKGROUND);
        
        initUI();
        loadDTRData();
    }
    
    private void initUI() {
        // Header Panel
        JPanel headerPanel = new JPanel(new BorderLayout());
        headerPanel.setBackground(Theme.SURFACE);
        headerPanel.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createMatteBorder(0, 0, 2, 0, Theme.PRIMARY),
            BorderFactory.createEmptyBorder(20, 25, 20, 25)
        ));
        
        File file = new File(dtrFilePath);
        String fileName = file.getName().replace(".txt", "");
        
        JLabel titleLabel = new JLabel(fileName);
        titleLabel.setFont(Theme.HEADER_FONT);
        titleLabel.setForeground(Theme.TEXT_PRIMARY);
        
        JLabel pathLabel = new JLabel("Path: " + dtrFilePath);
        pathLabel.setFont(Theme.SMALL_FONT);
        pathLabel.setForeground(Theme.TEXT_SECONDARY);
        
        JPanel titlePanel = new JPanel(new BorderLayout());
        titlePanel.setBackground(Theme.SURFACE);
        titlePanel.add(titleLabel, BorderLayout.NORTH);
        titlePanel.add(pathLabel, BorderLayout.CENTER);
        
        headerPanel.add(titlePanel, BorderLayout.CENTER);
        add(headerPanel, BorderLayout.NORTH);
        
        // Table Panel
        String[] columns = {"Date", "Day", "AM Arrival", "AM Departure", "PM Arrival", "PM Departure", "Total Hours"};
        tableModel = new DefaultTableModel(columns, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false; // Read-only
            }
        };
        
        table = new JTable(tableModel);
        table.setFont(Theme.REGULAR_FONT);
        table.setRowHeight(35);
        table.getTableHeader().setFont(Theme.TITLE_FONT);
        table.getTableHeader().setBackground(Theme.PRIMARY);
        table.getTableHeader().setForeground(Color.WHITE);
        table.setShowGrid(true);
        table.setGridColor(Theme.BORDER);
        table.setSelectionBackground(new Color(0x007AFF, true).brighter());
        
        // Set column widths
        table.getColumnModel().getColumn(0).setPreferredWidth(120); // Date
        table.getColumnModel().getColumn(1).setPreferredWidth(80);  // Day
        table.getColumnModel().getColumn(2).setPreferredWidth(100); // AM Arrival
        table.getColumnModel().getColumn(3).setPreferredWidth(100); // AM Departure
        table.getColumnModel().getColumn(4).setPreferredWidth(100); // PM Arrival
        table.getColumnModel().getColumn(5).setPreferredWidth(100); // PM Departure
        table.getColumnModel().getColumn(6).setPreferredWidth(100); // Total Hours
        
        JScrollPane scrollPane = new JScrollPane(table);
        scrollPane.setBorder(BorderFactory.createEmptyBorder(20, 25, 20, 25));
        scrollPane.getViewport().setBackground(Theme.BACKGROUND);
        add(scrollPane, BorderLayout.CENTER);
        
        // Button Panel
        JPanel buttonPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 15, 15));
        buttonPanel.setBackground(Theme.SURFACE);
        buttonPanel.setBorder(BorderFactory.createMatteBorder(2, 0, 0, 0, Theme.BORDER));
        
        JButton closeButton = Theme.createSecondaryButton("Close");
        closeButton.setPreferredSize(new Dimension(120, 40));
        closeButton.addActionListener(e -> dispose());
        
        JButton deleteButton = new JButton("Delete DTR");
        deleteButton.setFont(Theme.TITLE_FONT);
        deleteButton.setPreferredSize(new Dimension(150, 40));
        deleteButton.setBackground(new Color(0xFF, 0x3B, 0x30));
        deleteButton.setForeground(Color.WHITE);
        deleteButton.setFocusPainted(false);
        deleteButton.setBorderPainted(false);
        deleteButton.setCursor(new Cursor(Cursor.HAND_CURSOR));
        deleteButton.addActionListener(e -> deleteDTR());
        
        JButton openFolderButton = Theme.createPrimaryButton("Open Folder");
        openFolderButton.setPreferredSize(new Dimension(150, 40));
        openFolderButton.addActionListener(e -> openDTRFolder());
        
        buttonPanel.add(deleteButton);
        buttonPanel.add(openFolderButton);
        buttonPanel.add(closeButton);
        
        add(buttonPanel, BorderLayout.SOUTH);
    }
    
    private void loadDTRData() {
        try {
            // Extract DTR name from file path
            String dtrName = new File(dtrFilePath).getName().replace(".txt", "");
            
            // Get DTR metadata (month/year)
            AttendanceService.DTRMetadata metadata = attendanceService.getDTRMetadata(userId, dtrName);
            if (metadata == null) {
                JOptionPane.showMessageDialog(this,
                    "Cannot find metadata for DTR: " + dtrName + "\n\nMake sure you've run the database migration (update_schema.sql).",
                    "Missing Metadata",
                    JOptionPane.WARNING_MESSAGE);
                return;
            }
            
            // Load actual records from database
            List<AttendanceRecord> records = attendanceService.getRecordsByDTR(userId, dtrName);
            
            // Create a map of date -> record for quick lookup
            Map<LocalDate, AttendanceRecord> recordMap = new HashMap<>();
            for (AttendanceRecord record : records) {
                recordMap.put(record.getDate(), record);
            }
            
            // Generate FULL calendar for the month
            YearMonth yearMonth = YearMonth.of(metadata.year, metadata.month);
            int daysInMonth = yearMonth.lengthOfMonth();
            
            System.out.println("\n📅 Generating full calendar for " + yearMonth + " (" + daysInMonth + " days)");
            
            double totalScheduledHours = 0;
            
            // Generate row for EACH day of the month
            for (int day = 1; day <= daysInMonth; day++) {
                LocalDate date = LocalDate.of(metadata.year, metadata.month, day);
                DayOfWeek dayOfWeek = date.getDayOfWeek();
                
                // Get record for this date (may be null)
                AttendanceRecord record = recordMap.get(date);
                
                // Format display
                String dateStr = date.format(DATE_FORMATTER);
                String dayStr = dayOfWeek.toString().substring(0, 3);
                String amArrival = record != null ? formatTime(record.getAmArrival()) : "---";
                String amDeparture = record != null ? formatTime(record.getAmDeparture()) : "---";
                String pmArrival = record != null ? formatTime(record.getPmArrival()) : "---";
                String pmDeparture = record != null ? formatTime(record.getPmDeparture()) : "---";
                
                // Calculate hours based on SCHEDULE (not actual times)
                String hours = calculateScheduledHours(record, dayOfWeek);
                if (!hours.equals("---")) {
                    totalScheduledHours += Double.parseDouble(hours);
                }
                
                tableModel.addRow(new Object[]{
                    dateStr, dayStr, amArrival, amDeparture, pmArrival, pmDeparture, hours
                });
            }
            
            // Add summary row
            tableModel.addRow(new Object[]{"", "", "", "", "", "TOTAL:", String.format("%.2f hrs", totalScheduledHours)});
            
            System.out.println("✅ Calendar generated with " + daysInMonth + " days, total scheduled: " + totalScheduledHours + " hrs");
            
        } catch (Exception e) {
            JOptionPane.showMessageDialog(this,
                "Error loading DTR: " + e.getMessage(),
                "Error",
                JOptionPane.ERROR_MESSAGE);
            e.printStackTrace();
        }
    }
    
    private Map<DayOfWeek, Schedule> loadUserSchedule() {
        Map<DayOfWeek, Schedule> scheduleMap = scheduleService.getAllSchedules(userId);
        System.out.println("📅 Loaded schedule for " + scheduleMap.size() + " active days");
        return scheduleMap;
    }
    
    private String formatTime(java.time.LocalTime time) {
        return time == null ? "---" : time.format(TIME_FORMATTER);
    }
    
    /**
     * Calculate hours based on user's SCHEDULE (not overtime)
     * Only counts hours if user actually logged time AND it's a scheduled work day
     */
    private String calculateScheduledHours(AttendanceRecord record, DayOfWeek dayOfWeek) {
        // Get schedule for this day
        Schedule schedule = userSchedule.get(dayOfWeek);
        
        // If no schedule or no record, no hours
        if (schedule == null || record == null) {
            return "---";
        }
        
        double totalMinutes = 0;
        
        // Calculate AM hours ONLY if scheduled AND user logged time
        if (schedule.getAmStart() != null && schedule.getAmEnd() != null &&
            record.getAmArrival() != null && record.getAmDeparture() != null) {
            
            long scheduledAmMinutes = java.time.Duration.between(
                schedule.getAmStart(),
                schedule.getAmEnd()
            ).toMinutes();
            
            totalMinutes += scheduledAmMinutes;
            System.out.println("  " + dayOfWeek + " AM: " + scheduledAmMinutes + " min (" + (scheduledAmMinutes/60.0) + " hrs)");
        }
        
        // Calculate PM hours ONLY if scheduled AND user logged time
        if (schedule.getPmStart() != null && schedule.getPmEnd() != null &&
            record.getPmArrival() != null && record.getPmDeparture() != null) {
            
            long scheduledPmMinutes = java.time.Duration.between(
                schedule.getPmStart(),
                schedule.getPmEnd()
            ).toMinutes();
            
            totalMinutes += scheduledPmMinutes;
            System.out.println("  " + dayOfWeek + " PM: " + scheduledPmMinutes + " min (" + (scheduledPmMinutes/60.0) + " hrs)");
        }
        
        if (totalMinutes == 0) {
            return "---";
        }
        
        double hours = totalMinutes / 60.0;
        System.out.println("  " + dayOfWeek + " TOTAL: " + hours + " hrs");
        return String.format("%.2f", hours);
    }
    

    
    private void openDTRFolder() {
        try {
            File file = new File(dtrFilePath);
            File folder = file.getParentFile();
            
            if (Desktop.isDesktopSupported()) {
                Desktop.getDesktop().open(folder);
            } else {
                JOptionPane.showMessageDialog(this,
                    "Desktop operations not supported on this system.",
                    "Error",
                    JOptionPane.ERROR_MESSAGE);
            }
        } catch (Exception e) {
            JOptionPane.showMessageDialog(this,
                "Error opening folder: " + e.getMessage(),
                "Error",
                JOptionPane.ERROR_MESSAGE);
        }
    }
    
    private void deleteDTR() {
        File file = new File(dtrFilePath);
        String fileName = file.getName().replace(".txt", "");
        
        int confirm = JOptionPane.showConfirmDialog(this,
            "⚠️ Are you sure you want to delete '" + fileName + "'?\n\nThis action cannot be undone.",
            "Confirm Delete",
            JOptionPane.YES_NO_OPTION,
            JOptionPane.WARNING_MESSAGE);
        
        if (confirm == JOptionPane.YES_OPTION) {
            try {
                if (file.delete()) {
                    JOptionPane.showMessageDialog(this,
                        "DTR deleted successfully!",
                        "Deleted",
                        JOptionPane.INFORMATION_MESSAGE);
                    dispose();
                } else {
                    JOptionPane.showMessageDialog(this,
                        "Failed to delete DTR file.",
                        "Error",
                        JOptionPane.ERROR_MESSAGE);
                }
            } catch (Exception e) {
                JOptionPane.showMessageDialog(this,
                    "Error deleting file: " + e.getMessage(),
                    "Error",
                    JOptionPane.ERROR_MESSAGE);
            }
        }
    }
}
