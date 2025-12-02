package com.truesight.gui;

import com.truesight.core.User;
import com.truesight.core.Schedule;
import com.truesight.core.ScheduleService;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.time.DayOfWeek;
import java.time.LocalTime;

public class SchedulePanel extends JPanel {
    private MainFrame mainFrame;
    private User currentUser;
    private ScheduleService scheduleService;
    private JTable scheduleTable;
    private DefaultTableModel tableModel;
    
    public SchedulePanel(MainFrame mainFrame) {
        this.mainFrame = mainFrame;
        this.scheduleService = new ScheduleService();
        
        setLayout(new BorderLayout());
        setBackground(Theme.BACKGROUND);
        setBorder(BorderFactory.createEmptyBorder(30, 30, 30, 30));

        // Header
        JPanel headerPanel = new JPanel(new BorderLayout());
        headerPanel.setBackground(Theme.BACKGROUND);
        headerPanel.setMaximumSize(new Dimension(Integer.MAX_VALUE, 60));
        
        JLabel header = new JLabel("Manage Work Schedule");
        header.setFont(Theme.SUBHEADER_FONT);
        header.setForeground(Theme.TEXT_PRIMARY);
        
        JButton backButton = Theme.createSecondaryButton("← Back to Dashboard");
        backButton.setPreferredSize(new Dimension(180, 40));
        backButton.addActionListener(e -> mainFrame.showPanel("DASHBOARD"));
        
        headerPanel.add(header, BorderLayout.WEST);
        headerPanel.add(backButton, BorderLayout.EAST);
        add(headerPanel, BorderLayout.NORTH);

        // Info Panel
        JPanel infoPanel = Theme.createCard();
        infoPanel.setLayout(new BoxLayout(infoPanel, BoxLayout.Y_AXIS));
        infoPanel.setMaximumSize(new Dimension(Integer.MAX_VALUE, 100));
        
        JLabel infoLabel = new JLabel("<html><b>Set your regular work schedule</b><br/>" +
                "This will be used to validate and improve OCR accuracy when scanning DTRs.</html>");
        infoLabel.setFont(Theme.REGULAR_FONT);
        infoLabel.setForeground(Theme.TEXT_SECONDARY);
        infoPanel.add(infoLabel);
        
        JPanel topPanel = new JPanel();
        topPanel.setLayout(new BoxLayout(topPanel, BoxLayout.Y_AXIS));
        topPanel.setBackground(Theme.BACKGROUND);
        topPanel.add(Box.createRigidArea(new Dimension(0, 20)));
        topPanel.add(infoPanel);
        topPanel.add(Box.createRigidArea(new Dimension(0, 20)));
        
        // Schedule Table
        String[] columns = {"Day", "AM Arrival", "AM Departure", "PM Arrival", "PM Departure"};
        tableModel = new DefaultTableModel(columns, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return column > 0; // All time columns are editable
            }
        };
        
        scheduleTable = new JTable(tableModel);
        scheduleTable.setFont(Theme.REGULAR_FONT);
        scheduleTable.setRowHeight(45);
        scheduleTable.getTableHeader().setFont(Theme.TITLE_FONT);
        scheduleTable.getTableHeader().setBackground(Theme.SURFACE);
        scheduleTable.getTableHeader().setForeground(Theme.TEXT_PRIMARY);
        scheduleTable.setShowGrid(true);
        scheduleTable.setGridColor(Theme.BORDER);
        
        // Enable copy-paste functionality
        scheduleTable.setSelectionMode(ListSelectionModel.MULTIPLE_INTERVAL_SELECTION);
        scheduleTable.setCellSelectionEnabled(true);
        
        // Add custom cell editor for time inputs
        TimeInputEditor timeEditor = new TimeInputEditor();
        for (int i = 1; i <= 4; i++) {
            scheduleTable.getColumnModel().getColumn(i).setCellEditor(timeEditor);
        }
        
        JScrollPane scrollPane = new JScrollPane(scheduleTable);
        scrollPane.setBorder(BorderFactory.createLineBorder(Theme.BORDER, 1));
        
        // Center Panel
        JPanel centerPanel = new JPanel(new BorderLayout());
        centerPanel.setBackground(Theme.BACKGROUND);
        centerPanel.add(topPanel, BorderLayout.NORTH);
        centerPanel.add(scrollPane, BorderLayout.CENTER);
        
        add(centerPanel, BorderLayout.CENTER);
        
        // Bottom Action Panel
        JPanel actionPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 12, 20));
        actionPanel.setBackground(Theme.BACKGROUND);
        
        JButton saveButton = Theme.createPrimaryButton("💾 Save Schedule");
        saveButton.setPreferredSize(new Dimension(160, 42));
        saveButton.addActionListener(e -> saveScheduleFromTable());
        
        JButton loadDefaultButton = Theme.createSecondaryButton("Load Default");
        loadDefaultButton.setPreferredSize(new Dimension(150, 42));
        loadDefaultButton.addActionListener(e -> loadDefaultSchedule());
        
        JButton clearButton = Theme.createSecondaryButton("Clear All");
        clearButton.setPreferredSize(new Dimension(120, 42));
        clearButton.addActionListener(e -> clearAllSchedules());
        
        JLabel tipLabel = new JLabel("<html><i>💡 Tip: Type 730 → 07:30, or 1430 → 14:30. Just digits, auto-formats!</i></html>");
        tipLabel.setFont(Theme.SMALL_FONT);
        tipLabel.setForeground(Theme.TEXT_SECONDARY);
        
        actionPanel.add(saveButton);
        actionPanel.add(loadDefaultButton);
        actionPanel.add(clearButton);
        actionPanel.add(Box.createRigidArea(new Dimension(20, 0)));
        actionPanel.add(tipLabel);
        
        add(actionPanel, BorderLayout.SOUTH);
    }

    public void setCurrentUser(User user) {
        this.currentUser = user;
        refreshScheduleTable();
    }
    
    private void refreshScheduleTable() {
        tableModel.setRowCount(0);
        
        if (currentUser == null) return;
        
        var schedules = scheduleService.getAllSchedules(currentUser.getId());
        
        for (DayOfWeek day : DayOfWeek.values()) {
            Schedule schedule = schedules.get(day);
            if (schedule != null) {
                tableModel.addRow(new Object[]{
                    day.toString(),
                    formatTimeForDisplay(schedule.getAmStart()),
                    formatTimeForDisplay(schedule.getAmEnd()),
                    formatTimeForDisplay(schedule.getPmStart()),
                    formatTimeForDisplay(schedule.getPmEnd())
                });
            } else {
                tableModel.addRow(new Object[]{
                    day.toString(), "", "", "", ""
                });
            }
        }
    }
    
    private String formatTimeForDisplay(LocalTime time) {
        if (time == null) return "";
        // Display as HH:mm for easier reading/editing
        return String.format("%02d:%02d", time.getHour(), time.getMinute());
    }
    
    private void saveScheduleFromTable() {
        if (currentUser == null) return;
        
        try {
            for (int row = 0; row < tableModel.getRowCount(); row++) {
                String dayStr = (String) tableModel.getValueAt(row, 0);
                DayOfWeek day = DayOfWeek.valueOf(dayStr.toUpperCase());
                
                String amArrivalStr = (String) tableModel.getValueAt(row, 1);
                String amDepartureStr = (String) tableModel.getValueAt(row, 2);
                String pmArrivalStr = (String) tableModel.getValueAt(row, 3);
                String pmDepartureStr = (String) tableModel.getValueAt(row, 4);
                
                // Skip if all fields are empty
                if (isAllEmpty(amArrivalStr, amDepartureStr, pmArrivalStr, pmDepartureStr)) {
                    scheduleService.deleteSchedule(currentUser.getId(), day);
                    continue;
                }
                
                LocalTime amArrival = parseTimeInput(amArrivalStr);
                LocalTime amDeparture = parseTimeInput(amDepartureStr);
                LocalTime pmArrival = parseTimeInput(pmArrivalStr);
                LocalTime pmDeparture = parseTimeInput(pmDepartureStr);
                
                Schedule schedule = new Schedule(day, amArrival, amDeparture, pmArrival, pmDeparture);
                scheduleService.saveSchedule(currentUser.getId(), schedule);
            }
            
            JOptionPane.showMessageDialog(this, 
                "✓ Schedule saved successfully!", 
                "Success", 
                JOptionPane.INFORMATION_MESSAGE);
            refreshScheduleTable();
            
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, 
                "Error saving schedule: " + ex.getMessage() + "\n\nPlease use format: HH:mm (e.g., 08:00, 13:30)", 
                "Error", 
                JOptionPane.ERROR_MESSAGE);
        }
    }
    
    private boolean isAllEmpty(String... values) {
        for (String val : values) {
            if (val != null && !val.trim().isEmpty()) {
                return false;
            }
        }
        return true;
    }
    
    private LocalTime parseTimeInput(String timeStr) {
        if (timeStr == null || timeStr.trim().isEmpty()) {
            return null;
        }
        
        timeStr = timeStr.trim();
        
        // Handle various formats: HH:mm, H:mm, HH:mm:ss
        if (timeStr.matches("\\d{1,2}:\\d{2}")) {
            String[] parts = timeStr.split(":");
            int hour = Integer.parseInt(parts[0]);
            int minute = Integer.parseInt(parts[1]);
            
            // Validate ranges
            if (hour < 0 || hour > 23 || minute < 0 || minute > 59) {
                throw new IllegalArgumentException("Invalid time: " + timeStr);
            }
            
            return LocalTime.of(hour, minute);
        } else if (timeStr.matches("\\d{1,2}:\\d{2}:\\d{2}")) {
            return LocalTime.parse(timeStr);
        } else {
            throw new IllegalArgumentException("Invalid time format: " + timeStr);
        }
    }
    
    private void clearAllSchedules() {
        if (currentUser == null) return;
        
        int confirm = JOptionPane.showConfirmDialog(this,
            "Are you sure you want to clear all schedules?",
            "Confirm Clear",
            JOptionPane.YES_NO_OPTION);
            
        if (confirm == JOptionPane.YES_OPTION) {
            scheduleService.clearAllSchedules(currentUser.getId());
            refreshScheduleTable();
            JOptionPane.showMessageDialog(this, "All schedules cleared!");
        }
    }
    
    private void loadDefaultSchedule() {
        if (currentUser == null) return;
        
        // Create dialog to choose schedule type
        JDialog scheduleDialog = new JDialog((Frame) SwingUtilities.getWindowAncestor(this), "Load Default Schedule", true);
        scheduleDialog.setSize(450, 280);
        scheduleDialog.setLocationRelativeTo(this);
        scheduleDialog.setLayout(new BorderLayout(10, 10));
        scheduleDialog.getContentPane().setBackground(Theme.BACKGROUND);
        
        JPanel contentPanel = new JPanel();
        contentPanel.setLayout(new BoxLayout(contentPanel, BoxLayout.Y_AXIS));
        contentPanel.setBackground(Theme.BACKGROUND);
        contentPanel.setBorder(BorderFactory.createEmptyBorder(20, 30, 20, 30));
        
        JLabel titleLabel = new JLabel("Select Default Schedule Type:");
        titleLabel.setFont(Theme.TITLE_FONT);
        titleLabel.setForeground(Theme.TEXT_PRIMARY);
        titleLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
        
        JRadioButton dayShiftButton = new JRadioButton("Day Shift (7:00 AM - 12:00 PM, 1:00 PM - 4:30 PM)");
        dayShiftButton.setFont(Theme.REGULAR_FONT);
        dayShiftButton.setBackground(Theme.BACKGROUND);
        dayShiftButton.setForeground(Theme.TEXT_PRIMARY);
        dayShiftButton.setAlignmentX(Component.LEFT_ALIGNMENT);
        dayShiftButton.setSelected(true);
        
        JRadioButton nightShiftButton = new JRadioButton("Night Shift (4:30 PM - 9:30 PM)");
        nightShiftButton.setFont(Theme.REGULAR_FONT);
        nightShiftButton.setBackground(Theme.BACKGROUND);
        nightShiftButton.setForeground(Theme.TEXT_PRIMARY);
        nightShiftButton.setAlignmentX(Component.LEFT_ALIGNMENT);
        
        ButtonGroup group = new ButtonGroup();
        group.add(dayShiftButton);
        group.add(nightShiftButton);
        
        JLabel daysLabel = new JLabel("Applied to: Monday - Friday");
        daysLabel.setFont(Theme.SMALL_FONT);
        daysLabel.setForeground(Theme.TEXT_SECONDARY);
        daysLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
        
        contentPanel.add(titleLabel);
        contentPanel.add(Box.createRigidArea(new Dimension(0, 20)));
        contentPanel.add(dayShiftButton);
        contentPanel.add(Box.createRigidArea(new Dimension(0, 10)));
        contentPanel.add(nightShiftButton);
        contentPanel.add(Box.createRigidArea(new Dimension(0, 15)));
        contentPanel.add(daysLabel);
        
        JPanel buttonPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 10));
        buttonPanel.setBackground(Theme.BACKGROUND);
        
        JButton okButton = Theme.createPrimaryButton("Load");
        okButton.setPreferredSize(new Dimension(100, 38));
        okButton.addActionListener(e -> {
            if (dayShiftButton.isSelected()) {
                loadDayShiftSchedule();
            } else {
                loadNightShiftSchedule();
            }
            scheduleDialog.dispose();
            refreshScheduleTable();
            JOptionPane.showMessageDialog(this, "✓ Default schedule loaded for Monday-Friday!");
        });
        
        JButton cancelButton = Theme.createSecondaryButton("Cancel");
        cancelButton.setPreferredSize(new Dimension(100, 38));
        cancelButton.addActionListener(e -> scheduleDialog.dispose());
        
        buttonPanel.add(cancelButton);
        buttonPanel.add(okButton);
        
        scheduleDialog.add(contentPanel, BorderLayout.CENTER);
        scheduleDialog.add(buttonPanel, BorderLayout.SOUTH);
        scheduleDialog.setVisible(true);
    }
    
    private void loadDayShiftSchedule() {
        // Monday to Friday: 7:00-12:00, 13:00-16:30
        for (DayOfWeek day : new DayOfWeek[]{DayOfWeek.MONDAY, DayOfWeek.TUESDAY, DayOfWeek.WEDNESDAY, DayOfWeek.THURSDAY, DayOfWeek.FRIDAY}) {
            Schedule schedule = new Schedule(day, 
                LocalTime.of(7, 0), 
                LocalTime.of(12, 0),
                LocalTime.of(13, 0), 
                LocalTime.of(16, 30)
            );
            scheduleService.saveSchedule(currentUser.getId(), schedule);
        }
        
        // Clear Saturday and Sunday
        scheduleService.deleteSchedule(currentUser.getId(), DayOfWeek.SATURDAY);
        scheduleService.deleteSchedule(currentUser.getId(), DayOfWeek.SUNDAY);
    }
    
    private void loadNightShiftSchedule() {
        // Monday to Friday: Night shift (16:30-21:30) - PM slot only
        for (DayOfWeek day : new DayOfWeek[]{DayOfWeek.MONDAY, DayOfWeek.TUESDAY, DayOfWeek.WEDNESDAY, DayOfWeek.THURSDAY, DayOfWeek.FRIDAY}) {
            Schedule schedule = new Schedule(day, 
                null,  // No AM shift
                null,
                LocalTime.of(16, 30),  // PM arrival
                LocalTime.of(21, 30)   // PM departure
            );
            scheduleService.saveSchedule(currentUser.getId(), schedule);
        }
        
        // Clear Saturday and Sunday
        scheduleService.deleteSchedule(currentUser.getId(), DayOfWeek.SATURDAY);
        scheduleService.deleteSchedule(currentUser.getId(), DayOfWeek.SUNDAY);
    }
    
    /**
     * Custom cell editor for time input with smart formatting and validation
     */
    class TimeInputEditor extends DefaultCellEditor {
        private JTextField textField;
        
        public TimeInputEditor() {
            super(new JTextField());
            textField = (JTextField) getComponent();
            textField.setFont(Theme.REGULAR_FONT);
            textField.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(Theme.PRIMARY, 2),
                BorderFactory.createEmptyBorder(5, 8, 5, 8)
            ));
            
            // Add document filter for smart input (limit to 4 digits)
            ((javax.swing.text.AbstractDocument) textField.getDocument()).setDocumentFilter(new javax.swing.text.DocumentFilter() {
                @Override
                public void insertString(FilterBypass fb, int offset, String string, javax.swing.text.AttributeSet attr) 
                        throws javax.swing.text.BadLocationException {
                    String current = fb.getDocument().getText(0, fb.getDocument().getLength());
                    String digits = (current + string).replaceAll("[^0-9]", "");
                    
                    if (digits.length() <= 4) {
                        super.insertString(fb, offset, string, attr);
                    }
                }
                
                @Override
                public void replace(FilterBypass fb, int offset, int length, String text, javax.swing.text.AttributeSet attrs) 
                        throws javax.swing.text.BadLocationException {
                    String current = fb.getDocument().getText(0, fb.getDocument().getLength());
                    String newText = current.substring(0, offset) + text + 
                                    current.substring(offset + length);
                    String digits = newText.replaceAll("[^0-9]", "");
                    
                    if (digits.length() <= 4) {
                        super.replace(fb, offset, length, text, attrs);
                    }
                }
            });
            
            // Add placeholder behavior
            textField.setForeground(Theme.TEXT_HINT);
            textField.addFocusListener(new java.awt.event.FocusAdapter() {
                public void focusGained(java.awt.event.FocusEvent evt) {
                    textField.setForeground(Theme.TEXT_PRIMARY);
                    textField.selectAll(); // Select all on focus for easy replacement
                }
                public void focusLost(java.awt.event.FocusEvent evt) {
                    String text = textField.getText().trim();
                    if (text.isEmpty()) {
                        textField.setForeground(Theme.TEXT_HINT);
                    }
                }
            });
        }
        
        @Override
        public Component getTableCellEditorComponent(JTable table, Object value,
                boolean isSelected, int row, int column) {
            textField.setText(value != null ? value.toString().replaceAll(":", "") : "");
            return textField;
        }
        
        @Override
        public Object getCellEditorValue() {
            String input = textField.getText().replaceAll("[^0-9]", "");
            
            if (input.isEmpty()) {
                return "";
            }
            
            // Smart formatting based on input length:
            // 1-2 digits: HH:00 (e.g., 7 → 07:00, 14 → 14:00)
            // 3-4 digits: HH:mm (e.g., 730 → 07:30, 1430 → 14:30)
            
            String hours, minutes;
            
            if (input.length() <= 2) {
                // Just hours (e.g., 7 → 07:00)
                hours = String.format("%02d", Integer.parseInt(input));
                minutes = "00";
            } else {
                // Hours and minutes (e.g., 730 → 07:30, 1430 → 14:30)
                hours = String.format("%02d", Integer.parseInt(input.substring(0, input.length() - 2)));
                minutes = input.substring(input.length() - 2);
            }
            
            return hours + ":" + minutes;
        }
    }
}
