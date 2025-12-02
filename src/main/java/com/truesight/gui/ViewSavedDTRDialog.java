package com.truesight.gui;

import com.truesight.core.AttendanceRecord;
import com.truesight.core.AttendanceService;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.io.File;
import java.time.format.DateTimeFormatter;
import java.util.List;

/**
 * Dialog to view saved DTR files with extracted data in a table
 */
public class ViewSavedDTRDialog extends JDialog {
    
    private JTable table;
    private DefaultTableModel tableModel;
    private AttendanceService attendanceService;
    private int userId;
    private String dtrFilePath;
    
    private static final DateTimeFormatter DATE_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd (EEE)");
    private static final DateTimeFormatter TIME_FORMATTER = DateTimeFormatter.ofPattern("HH:mm:ss");
    
    public ViewSavedDTRDialog(Frame owner, int userId, String dtrFilePath) {
        super(owner, "View DTR", true);
        this.userId = userId;
        this.dtrFilePath = dtrFilePath;
        this.attendanceService = new AttendanceService();
        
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
        
        JLabel titleLabel = new JLabel("📄 " + fileName);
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
        
        JButton deleteButton = new JButton("🗑️ Delete DTR");
        deleteButton.setFont(Theme.TITLE_FONT);
        deleteButton.setPreferredSize(new Dimension(150, 40));
        deleteButton.setBackground(new Color(0xFF, 0x3B, 0x30));
        deleteButton.setForeground(Color.WHITE);
        deleteButton.setFocusPainted(false);
        deleteButton.setBorderPainted(false);
        deleteButton.setCursor(new Cursor(Cursor.HAND_CURSOR));
        deleteButton.addActionListener(e -> deleteDTR());
        
        JButton openFolderButton = Theme.createPrimaryButton("📁 Open Folder");
        openFolderButton.setPreferredSize(new Dimension(150, 40));
        openFolderButton.addActionListener(e -> openDTRFolder());
        
        buttonPanel.add(deleteButton);
        buttonPanel.add(openFolderButton);
        buttonPanel.add(closeButton);
        
        add(buttonPanel, BorderLayout.SOUTH);
    }
    
    private void loadDTRData() {
        try {
            List<AttendanceRecord> records = attendanceService.loadDTRFromFile(userId, dtrFilePath);
            
            if (records.isEmpty()) {
                JOptionPane.showMessageDialog(this,
                    "No data found in this DTR file.",
                    "Empty DTR",
                    JOptionPane.INFORMATION_MESSAGE);
                return;
            }
            
            // Populate table
            for (AttendanceRecord record : records) {
                String date = record.getDate().format(DATE_FORMATTER);
                String day = record.getDate().getDayOfWeek().toString().substring(0, 3);
                String amArrival = formatTime(record.getAmArrival());
                String amDeparture = formatTime(record.getAmDeparture());
                String pmArrival = formatTime(record.getPmArrival());
                String pmDeparture = formatTime(record.getPmDeparture());
                String totalHours = calculateTotalHours(record);
                
                tableModel.addRow(new Object[]{
                    date, day, amArrival, amDeparture, pmArrival, pmDeparture, totalHours
                });
            }
            
            // Add summary row
            tableModel.addRow(new Object[]{"", "", "", "", "", "TOTAL:", calculateGrandTotal(records)});
            
        } catch (Exception e) {
            JOptionPane.showMessageDialog(this,
                "Error loading DTR: " + e.getMessage(),
                "Error",
                JOptionPane.ERROR_MESSAGE);
        }
    }
    
    private String formatTime(java.time.LocalTime time) {
        return time == null ? "---" : time.format(TIME_FORMATTER);
    }
    
    private String calculateTotalHours(AttendanceRecord record) {
        double totalMinutes = 0;
        
        // Calculate AM hours
        if (record.getAmArrival() != null && record.getAmDeparture() != null) {
            long amMinutes = java.time.Duration.between(
                record.getAmArrival(), 
                record.getAmDeparture()
            ).toMinutes();
            totalMinutes += amMinutes;
        }
        
        // Calculate PM hours
        if (record.getPmArrival() != null && record.getPmDeparture() != null) {
            long pmMinutes = java.time.Duration.between(
                record.getPmArrival(), 
                record.getPmDeparture()
            ).toMinutes();
            totalMinutes += pmMinutes;
        }
        
        if (totalMinutes == 0) {
            return "---";
        }
        
        double hours = totalMinutes / 60.0;
        return String.format("%.2f hrs", hours);
    }
    
    private String calculateGrandTotal(List<AttendanceRecord> records) {
        double totalMinutes = 0;
        
        for (AttendanceRecord record : records) {
            // AM hours
            if (record.getAmArrival() != null && record.getAmDeparture() != null) {
                totalMinutes += java.time.Duration.between(
                    record.getAmArrival(), 
                    record.getAmDeparture()
                ).toMinutes();
            }
            
            // PM hours
            if (record.getPmArrival() != null && record.getPmDeparture() != null) {
                totalMinutes += java.time.Duration.between(
                    record.getPmArrival(), 
                    record.getPmDeparture()
                ).toMinutes();
            }
        }
        
        double hours = totalMinutes / 60.0;
        return String.format("%.2f hrs", hours);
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
                        "✅ DTR deleted successfully!",
                        "Deleted",
                        JOptionPane.INFORMATION_MESSAGE);
                    dispose();
                } else {
                    JOptionPane.showMessageDialog(this,
                        "❌ Failed to delete DTR file.",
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
