package com.truesight.gui;

import com.truesight.core.AttendanceRecord;
import com.truesight.core.AttendanceService;
import com.truesight.core.Schedule;
import com.truesight.core.ScheduleService;
import com.truesight.core.TimeCalculator;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.TableCellEditor;
import javax.swing.text.AbstractDocument;
import javax.swing.text.AttributeSet;
import javax.swing.text.BadLocationException;
import javax.swing.text.DocumentFilter;
import java.awt.*;
import java.awt.event.ActionEvent;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.time.format.TextStyle;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Manual DTR Calculator - allows users to manually input DTR data with smart time formatting
 */
public class DTRCalculatorDialog extends JDialog {
    
    private JTable table;
    private DefaultTableModel tableModel;
    private int userId;
    private int month;
    private int year;
    private JLabel totalHoursLabel;
    private boolean hasUnsavedChanges = false;
    private ScheduleService scheduleService;
    private Map<DayOfWeek, Schedule> userSchedule;
    
    private static final DateTimeFormatter TIME_FORMATTER = DateTimeFormatter.ofPattern("HH:mm:ss");
    
    public DTRCalculatorDialog(Frame owner, int userId) {
        super(owner, "DTR Calculator", true);
        this.userId = userId;
        this.scheduleService = new ScheduleService();
        this.userSchedule = new HashMap<>();
        
        // Load user's schedule
        loadUserSchedule();
        
        // Prompt for month/year
        if (!promptForMonth()) {
            dispose();
            return;
        }
        
        setSize(1100, 750);
        setLocationRelativeTo(owner);
        setLayout(new BorderLayout());
        getContentPane().setBackground(Theme.BACKGROUND);
        
        initUI();
        createMonthTable();
    }
    
    private void loadUserSchedule() {
        Map<DayOfWeek, Schedule> schedules = scheduleService.getAllSchedules(userId);
        userSchedule.clear();
        for (Map.Entry<DayOfWeek, Schedule> entry : schedules.entrySet()) {
            Schedule schedule = entry.getValue();
            if (schedule.isActive()) {
                userSchedule.put(entry.getKey(), schedule);
            }
        }
    }
    
    private boolean promptForMonth() {
        JDialog monthDialog = new JDialog(this, "Select Month", true);
        monthDialog.setSize(400, 230);
        monthDialog.setLocationRelativeTo(this);
        monthDialog.setLayout(new BorderLayout());
        monthDialog.getContentPane().setBackground(Theme.BACKGROUND);
        
        JPanel headerPanel = new JPanel();
        headerPanel.setBackground(Theme.PRIMARY);
        headerPanel.setBorder(BorderFactory.createEmptyBorder(20, 25, 20, 25));
        JLabel headerLabel = new JLabel("📅 Calculate DTR for which month?");
        headerLabel.setFont(Theme.SUBHEADER_FONT);
        headerLabel.setForeground(Color.WHITE);
        headerPanel.add(headerLabel);
        monthDialog.add(headerPanel, BorderLayout.NORTH);
        
        JPanel contentPanel = new JPanel(new FlowLayout(FlowLayout.CENTER, 20, 30));
        contentPanel.setBackground(Theme.BACKGROUND);
        
        JLabel monthLabel = new JLabel("Month:");
        monthLabel.setFont(Theme.TITLE_FONT);
        String[] months = {"January", "February", "March", "April", "May", "June",
                          "July", "August", "September", "October", "November", "December"};
        JComboBox<String> monthCombo = new JComboBox<>(months);
        monthCombo.setFont(Theme.REGULAR_FONT);
        monthCombo.setSelectedIndex(LocalDate.now().getMonthValue() - 1);
        
        JLabel yearLabel = new JLabel("Year:");
        yearLabel.setFont(Theme.TITLE_FONT);
        JSpinner yearSpinner = new JSpinner(new SpinnerNumberModel(
            LocalDate.now().getYear(), 2020, 2030, 1
        ));
        yearSpinner.setFont(Theme.REGULAR_FONT);
        
        contentPanel.add(monthLabel);
        contentPanel.add(monthCombo);
        contentPanel.add(Box.createRigidArea(new Dimension(20, 0)));
        contentPanel.add(yearLabel);
        contentPanel.add(yearSpinner);
        monthDialog.add(contentPanel, BorderLayout.CENTER);
        
        JPanel buttonPanel = new JPanel(new FlowLayout(FlowLayout.CENTER, 15, 15));
        buttonPanel.setBackground(Theme.BACKGROUND);
        
        final boolean[] confirmed = {false};
        
        JButton okButton = Theme.createPrimaryButton("Continue");
        okButton.setPreferredSize(new Dimension(120, 40));
        okButton.addActionListener(e -> {
            confirmed[0] = true;
            this.month = monthCombo.getSelectedIndex() + 1;
            this.year = (Integer) yearSpinner.getValue();
            monthDialog.dispose();
        });
        
        JButton cancelButton = Theme.createSecondaryButton("Cancel");
        cancelButton.setPreferredSize(new Dimension(120, 40));
        cancelButton.addActionListener(e -> monthDialog.dispose());
        
        buttonPanel.add(okButton);
        buttonPanel.add(cancelButton);
        monthDialog.add(buttonPanel, BorderLayout.SOUTH);
        
        monthDialog.setVisible(true);
        return confirmed[0];
    }
    
    private void initUI() {
        // Header
        JPanel headerPanel = new JPanel(new BorderLayout());
        headerPanel.setBackground(Theme.SURFACE);
        headerPanel.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createMatteBorder(0, 0, 2, 0, Theme.PRIMARY),
            BorderFactory.createEmptyBorder(20, 25, 20, 25)
        ));
        
        String monthName = LocalDate.of(year, month, 1).getMonth()
            .getDisplayName(TextStyle.FULL, Locale.ENGLISH);
        
        JLabel titleLabel = new JLabel("🧮 DTR Calculator - " + monthName + " " + year);
        titleLabel.setFont(Theme.HEADER_FONT);
        titleLabel.setForeground(Theme.TEXT_PRIMARY);
        
        JLabel instructionLabel = new JLabel("Enter times as 6 digits (e.g., 071424 = 07:14:24, 124544 = 12:45:44)");
        instructionLabel.setFont(Theme.SMALL_FONT);
        instructionLabel.setForeground(Theme.TEXT_SECONDARY);
        
        JPanel titlePanel = new JPanel(new BorderLayout());
        titlePanel.setBackground(Theme.SURFACE);
        titlePanel.add(titleLabel, BorderLayout.NORTH);
        titlePanel.add(instructionLabel, BorderLayout.CENTER);
        
        totalHoursLabel = new JLabel("Total Hours: 0.00 hrs");
        totalHoursLabel.setFont(Theme.TITLE_FONT);
        totalHoursLabel.setForeground(Theme.PRIMARY);
        
        headerPanel.add(titlePanel, BorderLayout.CENTER);
        headerPanel.add(totalHoursLabel, BorderLayout.EAST);
        add(headerPanel, BorderLayout.NORTH);
        
        // Button Panel
        JPanel buttonPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 15, 15));
        buttonPanel.setBackground(Theme.SURFACE);
        buttonPanel.setBorder(BorderFactory.createMatteBorder(2, 0, 0, 0, Theme.BORDER));
        
        JButton newButton = Theme.createSecondaryButton("🔄 New Month");
        newButton.setPreferredSize(new Dimension(150, 40));
        newButton.addActionListener(e -> handleNew());
        
        JButton saveButton = Theme.createPrimaryButton("💾 Save DTR");
        saveButton.setPreferredSize(new Dimension(150, 40));
        saveButton.addActionListener(e -> handleSave());
        
        JButton closeButton = Theme.createSecondaryButton("Close");
        closeButton.setPreferredSize(new Dimension(120, 40));
        closeButton.addActionListener(e -> handleClose());
        
        buttonPanel.add(newButton);
        buttonPanel.add(saveButton);
        buttonPanel.add(closeButton);
        
        add(buttonPanel, BorderLayout.SOUTH);
    }
    
    private void createMonthTable() {
        String[] columns = {"Date", "Day", "AM Arrival", "AM Departure", "PM Arrival", "PM Departure", "Total Hours"};
        tableModel = new DefaultTableModel(columns, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return column >= 2 && column <= 5; // Only time columns editable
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
        
        // Customize tab behavior to skip non-editable columns
        table.setSurrendersFocusOnKeystroke(true);
        table.putClientProperty("JTable.autoStartsEdit", Boolean.TRUE);
        
        // Add custom key bindings to skip non-editable columns on Tab
        InputMap im = table.getInputMap(JComponent.WHEN_ANCESTOR_OF_FOCUSED_COMPONENT);
        ActionMap am = table.getActionMap();
        
        // Override Tab key
        im.put(KeyStroke.getKeyStroke(java.awt.event.KeyEvent.VK_TAB, 0), "tabNext");
        am.put("tabNext", new AbstractAction() {
            @Override
            public void actionPerformed(java.awt.event.ActionEvent e) {
                moveToNextEditableCell(1);
            }
        });
        
        // Override Shift+Tab key
        im.put(KeyStroke.getKeyStroke(java.awt.event.KeyEvent.VK_TAB, java.awt.event.InputEvent.SHIFT_DOWN_MASK), "tabPrevious");
        am.put("tabPrevious", new AbstractAction() {
            @Override
            public void actionPerformed(java.awt.event.ActionEvent e) {
                moveToNextEditableCell(-1);
            }
        });
        
        // Use smart time editor for time columns
        SmartTimeEditor timeEditor = new SmartTimeEditor();
        table.getColumnModel().getColumn(2).setCellEditor(timeEditor); // AM Arrival
        table.getColumnModel().getColumn(3).setCellEditor(timeEditor); // AM Departure
        table.getColumnModel().getColumn(4).setCellEditor(timeEditor); // PM Arrival
        table.getColumnModel().getColumn(5).setCellEditor(timeEditor); // PM Departure
        
        // Generate rows for all days in month
        LocalDate firstDay = LocalDate.of(year, month, 1);
        int daysInMonth = firstDay.lengthOfMonth();
        
        for (int day = 1; day <= daysInMonth; day++) {
            LocalDate date = LocalDate.of(year, month, day);
            String dateStr = date.format(DateTimeFormatter.ofPattern("yyyy-MM-dd"));
            String dayName = date.getDayOfWeek().getDisplayName(TextStyle.SHORT, Locale.ENGLISH);
            
            tableModel.addRow(new Object[]{dateStr, dayName, "", "", "", "", "0.00 hrs"});
        }
        
        // Listen for changes to mark as unsaved
        tableModel.addTableModelListener(e -> {
            hasUnsavedChanges = true;
            if (e.getColumn() >= 2 && e.getColumn() <= 5) {
                int row = e.getFirstRow();
                updateRowTotal(row);
                updateGrandTotal();
            }
        });
        
        JScrollPane scrollPane = new JScrollPane(table);
        scrollPane.setBorder(BorderFactory.createEmptyBorder(20, 25, 20, 25));
        add(scrollPane, BorderLayout.CENTER);
    }
    
    private void updateRowTotal(int row) {
        try {
            String dayName = (String) tableModel.getValueAt(row, 1);
            String amArrStr = (String) tableModel.getValueAt(row, 2);
            String amDepStr = (String) tableModel.getValueAt(row, 3);
            String pmArrStr = (String) tableModel.getValueAt(row, 4);
            String pmDepStr = (String) tableModel.getValueAt(row, 5);
            
            LocalTime amArr = parseTime(amArrStr);
            LocalTime amDep = parseTime(amDepStr);
            LocalTime pmArr = parseTime(pmArrStr);
            LocalTime pmDep = parseTime(pmDepStr);
            
            // Get schedule for this day of week
            DayOfWeek dow = parseDayOfWeek(dayName);
            Schedule schedule = userSchedule.get(dow);
            
            double totalHours;
            if (schedule != null) {
                // Use schedule-constrained calculation
                totalHours = TimeCalculator.calculateTotalHoursWithSchedule(
                    amArr, amDep, pmArr, pmDep,
                    schedule.getAmStart(), schedule.getAmEnd(),
                    schedule.getPmStart(), schedule.getPmEnd()
                );
            } else {
                // No schedule for this day, calculate normally
                totalHours = TimeCalculator.calculateTotalHours(amArr, amDep, pmArr, pmDep);
            }
            
            tableModel.setValueAt(String.format("%.2f hrs", totalHours), row, 6);
            
        } catch (Exception e) {
            tableModel.setValueAt("0.00 hrs", row, 6);
        }
    }
    
    private DayOfWeek parseDayOfWeek(String dayName) {
        if (dayName == null || dayName.isEmpty()) return null;
        try {
            // Extract first 3 letters and convert to DayOfWeek enum
            String shortName = dayName.toUpperCase().substring(0, 3);
            switch (shortName) {
                case "MON": return DayOfWeek.MONDAY;
                case "TUE": return DayOfWeek.TUESDAY;
                case "WED": return DayOfWeek.WEDNESDAY;
                case "THU": return DayOfWeek.THURSDAY;
                case "FRI": return DayOfWeek.FRIDAY;
                case "SAT": return DayOfWeek.SATURDAY;
                case "SUN": return DayOfWeek.SUNDAY;
                default: return null;
            }
        } catch (Exception e) {
            return null;
        }
    }
    
    private void moveToNextEditableCell(int direction) {
        int currentRow = table.getSelectedRow();
        int currentCol = table.getSelectedColumn();
        
        if (currentRow < 0 || currentCol < 0) {
            // No selection, start at first editable cell
            table.changeSelection(0, 2, false, false);
            table.editCellAt(0, 2);
            return;
        }
        
        // Stop editing current cell
        if (table.isEditing()) {
            table.getCellEditor().stopCellEditing();
        }
        
        int nextRow = currentRow;
        int nextCol = currentCol + direction;
        
        // Find next editable cell (columns 2-5 are editable)
        while (true) {
            // Wrap to next/previous row if needed
            if (nextCol > 5) {
                nextCol = 2;
                nextRow++;
            } else if (nextCol < 2) {
                nextCol = 5;
                nextRow--;
            }
            
            // Check bounds
            if (nextRow < 0 || nextRow >= table.getRowCount()) {
                break; // Reached table boundary
            }
            
            // Found editable cell
            if (nextCol >= 2 && nextCol <= 5) {
                table.changeSelection(nextRow, nextCol, false, false);
                table.editCellAt(nextRow, nextCol);
                table.getEditorComponent().requestFocusInWindow();
                break;
            }
        }
    }
    
    private void updateGrandTotal() {
        double grandTotal = 0;
        for (int row = 0; row < tableModel.getRowCount(); row++) {
            String totalStr = (String) tableModel.getValueAt(row, 6);
            try {
                double hours = Double.parseDouble(totalStr.replace(" hrs", ""));
                grandTotal += hours;
            } catch (Exception e) {
                // Skip
            }
        }
        totalHoursLabel.setText(String.format("Total Hours: %.2f hrs", grandTotal));
    }
    
    private LocalTime parseTime(String str) {
        if (str == null || str.trim().isEmpty()) return null;
        try {
            return LocalTime.parse(str, TIME_FORMATTER);
        } catch (Exception e) {
            return null;
        }
    }
    
    private void handleNew() {
        if (hasUnsavedChanges) {
            int confirm = JOptionPane.showConfirmDialog(this,
                "⚠️ You have unsaved changes!\n\nDo you want to continue without saving?",
                "Unsaved Changes",
                JOptionPane.YES_NO_OPTION,
                JOptionPane.WARNING_MESSAGE);
            
            if (confirm != JOptionPane.YES_OPTION) {
                return;
            }
        }
        
        dispose();
        new DTRCalculatorDialog((Frame) getOwner(), userId).setVisible(true);
    }
    
    private void handleSave() {
        // Prompt for DTR name
        String dtrName = JOptionPane.showInputDialog(this,
            "Enter a name for this DTR:",
            "Save DTR",
            JOptionPane.QUESTION_MESSAGE);
        
        if (dtrName == null || dtrName.trim().isEmpty()) {
            return;
        }
        
        // Sanitize filename
        dtrName = dtrName.replaceAll("[^a-zA-Z0-9_\\-]", "_");
        
        // Collect records
        List<AttendanceRecord> records = new ArrayList<>();
        for (int row = 0; row < tableModel.getRowCount(); row++) {
            String dateStr = (String) tableModel.getValueAt(row, 0);
            LocalDate date = LocalDate.parse(dateStr);
            
            LocalTime amArr = parseTime((String) tableModel.getValueAt(row, 2));
            LocalTime amDep = parseTime((String) tableModel.getValueAt(row, 3));
            LocalTime pmArr = parseTime((String) tableModel.getValueAt(row, 4));
            LocalTime pmDep = parseTime((String) tableModel.getValueAt(row, 5));
            
            // Only add if at least one time is filled
            if (amArr != null || amDep != null || pmArr != null || pmDep != null) {
                records.add(new AttendanceRecord(date, amArr, amDep, pmArr, pmDep));
            }
        }
        
        if (records.isEmpty()) {
            JOptionPane.showMessageDialog(this,
                "No data to save!",
                "Empty DTR",
                JOptionPane.WARNING_MESSAGE);
            return;
        }
        
        // Save
        AttendanceService service = new AttendanceService();
        service.saveRecords(userId, records, dtrName);
        
        hasUnsavedChanges = false;
        
        JOptionPane.showMessageDialog(this,
            "✅ DTR saved successfully!\n\n" + records.size() + " day(s) saved.",
            "Saved",
            JOptionPane.INFORMATION_MESSAGE);
    }
    
    private void handleClose() {
        if (hasUnsavedChanges) {
            int confirm = JOptionPane.showConfirmDialog(this,
                "⚠️ You have unsaved changes!\n\nDo you want to close without saving?",
                "Unsaved Changes",
                JOptionPane.YES_NO_OPTION,
                JOptionPane.WARNING_MESSAGE);
            
            if (confirm != JOptionPane.YES_OPTION) {
                return;
            }
        }
        dispose();
    }
    
    /**
     * Smart time editor that converts 6-digit input to HH:mm:ss format
     * e.g., 071424 → 07:14:24, 124544 → 12:45:44
     */
    class SmartTimeEditor extends DefaultCellEditor {
        private JTextField textField;
        
        public SmartTimeEditor() {
            super(new JTextField());
            textField = (JTextField) getComponent();
            textField.setFont(Theme.REGULAR_FONT);
            
            // Add document filter to auto-format on input
            ((AbstractDocument) textField.getDocument()).setDocumentFilter(new DocumentFilter() {
                @Override
                public void insertString(FilterBypass fb, int offset, String string, AttributeSet attr) 
                        throws BadLocationException {
                    String current = fb.getDocument().getText(0, fb.getDocument().getLength());
                    String digits = (current + string).replaceAll("[^0-9]", "");
                    
                    if (digits.length() <= 6) {
                        super.insertString(fb, offset, string, attr);
                    }
                }
                
                @Override
                public void replace(FilterBypass fb, int offset, int length, String text, AttributeSet attrs) 
                        throws BadLocationException {
                    String current = fb.getDocument().getText(0, fb.getDocument().getLength());
                    String newText = current.substring(0, offset) + text + 
                                    current.substring(offset + length);
                    String digits = newText.replaceAll("[^0-9]", "");
                    
                    if (digits.length() <= 6) {
                        super.replace(fb, offset, length, text, attrs);
                    }
                }
            });
        }
        
        @Override
        public Object getCellEditorValue() {
            String input = textField.getText().replaceAll("[^0-9]", "");
            
            if (input.isEmpty()) {
                return "";
            }
            
            // Smart formatting based on input length:
            // 1-2 digits: HH:00:00 (e.g., 7 → 07:00:00)
            // 3-4 digits: HH:mm:00 (e.g., 718 → 07:18:00, 1430 → 14:30:00)
            // 5-6 digits: HH:mm:ss (e.g., 71824 → 07:18:24, 143045 → 14:30:45)
            
            String hours, minutes, seconds;
            
            if (input.length() <= 2) {
                // Just hours (e.g., 7 → 07:00:00)
                hours = String.format("%02d", Integer.parseInt(input));
                minutes = "00";
                seconds = "00";
            } else if (input.length() <= 4) {
                // Hours and minutes (e.g., 718 → 07:18, 1430 → 14:30)
                hours = String.format("%02d", Integer.parseInt(input.substring(0, input.length() - 2)));
                minutes = input.substring(input.length() - 2);
                seconds = "00";
            } else {
                // Hours, minutes, and seconds (e.g., 71824 → 07:18:24)
                int len = input.length();
                hours = String.format("%02d", Integer.parseInt(input.substring(0, len - 4)));
                minutes = input.substring(len - 4, len - 2);
                seconds = input.substring(len - 2);
            }
            
            return hours + ":" + minutes + ":" + seconds;
        }
        
        @Override
        public Component getTableCellEditorComponent(JTable table, Object value, 
                                                     boolean isSelected, int row, int column) {
            textField.setText(value != null ? value.toString().replaceAll(":", "") : "");
            return textField;
        }
    }
}
