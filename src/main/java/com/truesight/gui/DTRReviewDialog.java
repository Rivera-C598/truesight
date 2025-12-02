package com.truesight.gui;

import com.truesight.core.AttendanceRecord;
import com.truesight.core.DTRParser;
import com.truesight.core.OCRService;
import com.truesight.core.AttendanceService;
import com.truesight.core.ScheduleService;
import com.truesight.core.SmartDTRExtractor;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.io.File;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

public class DTRReviewDialog extends JDialog {

    private JTable table;
    private DefaultTableModel tableModel;
    private int userId;
    private AttendanceService attendanceService;
    private ScheduleService scheduleService;
    private OCRService ocrService;
    private DTRParser dtrParser;
    private File imageFile;
    private JTextArea rawOCRTextArea;
    private JComboBox<String> monthCombo;
    private JSpinner yearSpinner;
    private String rawOCRText = "";
    private int presetYear;
    private int presetMonth;

    public DTRReviewDialog(Frame owner, File imageFile, int userId, int year, int month) {
        super(owner, "Review DTR Data", true);
        this.imageFile = imageFile;
        this.userId = userId;
        this.presetYear = year;
        this.presetMonth = month;
        this.ocrService = new OCRService();
        this.attendanceService = new AttendanceService();
        this.scheduleService = new ScheduleService();
        this.dtrParser = new DTRParser(scheduleService, userId);

        setSize(1100, 700);
        setLocationRelativeTo(owner);
        setLayout(new BorderLayout());
        getContentPane().setBackground(Theme.BACKGROUND);
        
        // ... (rest of constructor setup)


        // Header
        JPanel headerPanel = new JPanel();
        headerPanel.setBackground(Theme.PRIMARY);
        headerPanel.setBorder(BorderFactory.createEmptyBorder(20, 25, 20, 25));
        
        JLabel header = new JLabel("Review Extracted Data");
        header.setFont(Theme.SUBHEADER_FONT);
        header.setForeground(Theme.WHITE);
        headerPanel.add(header);
        
        add(headerPanel, BorderLayout.NORTH);
        
        // Month/Year Selector Panel
        JPanel selectorPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 15, 10));
        selectorPanel.setBackground(Theme.SURFACE);
        selectorPanel.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createMatteBorder(0, 0, 1, 0, Theme.BORDER),
            BorderFactory.createEmptyBorder(10, 25, 10, 25)
        ));
        
        JLabel monthLabel = new JLabel("DTR Month:");
        monthLabel.setFont(Theme.TITLE_FONT);
        monthLabel.setForeground(Theme.TEXT_PRIMARY);
        
        String[] months = {"January", "February", "March", "April", "May", "June",
                          "July", "August", "September", "October", "November", "December"};
        monthCombo = new JComboBox<>(months);
        monthCombo.setFont(Theme.REGULAR_FONT);
        monthCombo.setSelectedIndex(presetMonth - 1);
        
        JLabel yearLabel = new JLabel("Year:");
        yearLabel.setFont(Theme.TITLE_FONT);
        yearLabel.setForeground(Theme.TEXT_PRIMARY);
        
        yearSpinner = new JSpinner(new SpinnerNumberModel(
            presetYear, 2020, 2030, 1
        ));
        yearSpinner.setFont(Theme.REGULAR_FONT);
        
        JButton reprocessButton = Theme.createSecondaryButton("Re-process with Context");
        reprocessButton.setPreferredSize(new Dimension(200, 35));
        reprocessButton.addActionListener(e -> processImage());
        
        selectorPanel.add(monthLabel);
        selectorPanel.add(monthCombo);
        selectorPanel.add(Box.createRigidArea(new Dimension(20, 0)));
        selectorPanel.add(yearLabel);
        selectorPanel.add(yearSpinner);
        selectorPanel.add(Box.createRigidArea(new Dimension(20, 0)));
        selectorPanel.add(reprocessButton);
        
        // Container for header and selector
        JPanel topPanel = new JPanel(new BorderLayout());
        topPanel.add(headerPanel, BorderLayout.NORTH);
        topPanel.add(selectorPanel, BorderLayout.CENTER);
        add(topPanel, BorderLayout.NORTH);

        // Table
        String[] columns = {"Date", "AM Arrival", "AM Departure", "PM Arrival", "PM Departure"};
        tableModel = new DefaultTableModel(columns, 0);
        table = new JTable(tableModel);
        table.setFont(Theme.REGULAR_FONT);
        table.setRowHeight(30);
        table.getTableHeader().setFont(Theme.TITLE_FONT);
        table.getTableHeader().setBackground(Theme.SURFACE);
        table.getTableHeader().setForeground(Theme.TEXT_PRIMARY);
        table.setShowGrid(true);
        table.setGridColor(Theme.BORDER);
        
        JScrollPane tableScrollPane = new JScrollPane(table);
        tableScrollPane.setBorder(BorderFactory.createEmptyBorder());
        
        // Raw OCR Text Viewer
        JPanel rawOCRPanel = new JPanel(new BorderLayout());
        rawOCRPanel.setBackground(Theme.BACKGROUND);
        
        JLabel rawOCRLabel = new JLabel("Raw OCR Text:");
        rawOCRLabel.setFont(Theme.TITLE_FONT);
        rawOCRLabel.setForeground(Theme.TEXT_PRIMARY);
        rawOCRLabel.setBorder(BorderFactory.createEmptyBorder(5, 10, 5, 10));
        
        rawOCRTextArea = new JTextArea();
        rawOCRTextArea.setFont(new Font("Consolas", Font.PLAIN, 12));
        rawOCRTextArea.setEditable(false);
        rawOCRTextArea.setLineWrap(true);
        rawOCRTextArea.setWrapStyleWord(false);
        rawOCRTextArea.setBackground(new Color(0x2D, 0x2D, 0x30));
        rawOCRTextArea.setForeground(new Color(0xD4, 0xD4, 0xD4));
        rawOCRTextArea.setCaretColor(Color.WHITE);
        rawOCRTextArea.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));
        
        JScrollPane rawOCRScrollPane = new JScrollPane(rawOCRTextArea);
        rawOCRScrollPane.setBorder(BorderFactory.createLineBorder(Theme.BORDER, 1));
        
        rawOCRPanel.add(rawOCRLabel, BorderLayout.NORTH);
        rawOCRPanel.add(rawOCRScrollPane, BorderLayout.CENTER);
        
        // Split pane: table on left, raw OCR on right
        JSplitPane splitPane = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, tableScrollPane, rawOCRPanel);
        splitPane.setDividerLocation(650);
        splitPane.setResizeWeight(0.6);
        splitPane.setBorder(BorderFactory.createEmptyBorder(20, 25, 20, 25));
        
        add(splitPane, BorderLayout.CENTER);

        // Buttons
        JPanel buttonPanel = new JPanel(new FlowLayout(FlowLayout.CENTER, 15, 20));
        buttonPanel.setBackground(Theme.BACKGROUND);
        
        JButton saveButton = Theme.createPrimaryButton("✓ Save Records");
        saveButton.setPreferredSize(new Dimension(160, 42));
        saveButton.addActionListener(e -> saveRecords());

        JButton cancelButton = Theme.createSecondaryButton("Cancel");
        cancelButton.setPreferredSize(new Dimension(120, 42));
        cancelButton.addActionListener(e -> dispose());

        buttonPanel.add(saveButton);
        buttonPanel.add(cancelButton);
        add(buttonPanel, BorderLayout.SOUTH);

        // Process Image
        processImage();
    }

    private void processImage() {
        // Create progress dialog
        JDialog progressDialog = new JDialog(this, "Processing DTR", true);
        progressDialog.setSize(450, 200);
        progressDialog.setLocationRelativeTo(this);
        progressDialog.setLayout(new BorderLayout());
        progressDialog.getContentPane().setBackground(Theme.BACKGROUND);
        progressDialog.setDefaultCloseOperation(JDialog.DO_NOTHING_ON_CLOSE);
        
        JPanel progressPanel = new JPanel();
        progressPanel.setLayout(new BoxLayout(progressPanel, BoxLayout.Y_AXIS));
        progressPanel.setBackground(Theme.BACKGROUND);
        progressPanel.setBorder(BorderFactory.createEmptyBorder(30, 30, 30, 30));
        
        JLabel statusLabel = new JLabel("Initializing...");
        statusLabel.setFont(Theme.TITLE_FONT);
        statusLabel.setAlignmentX(Component.CENTER_ALIGNMENT);
        
        JProgressBar progressBar = new JProgressBar();
        progressBar.setIndeterminate(true);
        progressBar.setPreferredSize(new Dimension(350, 30));
        progressBar.setMaximumSize(new Dimension(350, 30));
        
        progressPanel.add(statusLabel);
        progressPanel.add(Box.createRigidArea(new Dimension(0, 20)));
        progressPanel.add(progressBar);
        
        progressDialog.add(progressPanel, BorderLayout.CENTER);
        
        SwingWorker<List<AttendanceRecord>, String> worker = new SwingWorker<>() {
            @Override
            protected List<AttendanceRecord> doInBackground() throws Exception {
                publish("📐 Scaling to 300 DPI...");
                Thread.sleep(200);
                
                publish("📏 Detecting and correcting skew...");
                Thread.sleep(200);
                
                publish("🧹 Removing noise...");
                Thread.sleep(200);
                
                publish("🎨 Enhancing contrast...");
                Thread.sleep(200);
                
                publish("✨ Sharpening image...");
                Thread.sleep(200);
                
                publish("🎯 Applying adaptive binarization...");
                Thread.sleep(200);
                
                publish("🔍 Running OCR extraction...");
                
                // Use progress callback
                rawOCRText = ocrService.extractText(imageFile, (stage, detail) -> {
                    publish(stage + (detail != null && !detail.isEmpty() ? ": " + detail : ""));
                });
                
                publish("🧠 Analyzing DTR structure...");
                Thread.sleep(200);
                
                // Get selected month/year
                int month = monthCombo.getSelectedIndex() + 1;
                int year = (Integer) yearSpinner.getValue();
                
                // Use SmartDTRExtractor with schedule context
                com.truesight.core.ScheduleService scheduleService = new com.truesight.core.ScheduleService();
                SmartDTRExtractor smartExtractor = new SmartDTRExtractor(scheduleService, userId, year, month);
                
                publish("📊 Extracting attendance data...");
                List<AttendanceRecord> records = smartExtractor.extract(rawOCRText);
                
                // Validate if this is actually a DTR
                if (!validateDTR(rawOCRText, records)) {
                    throw new IllegalArgumentException("This doesn't appear to be a valid DTR image. Could not detect day numbers (1, 2, 3...) or day names.");
                }
                
                return records;
            }
            
            @Override
            protected void process(java.util.List<String> chunks) {
                for (String status : chunks) {
                    statusLabel.setText(status);
                }
            }

            @Override
            protected void done() {
                progressDialog.dispose();
                try {
                    List<AttendanceRecord> records = get();
                    
                    // Show raw OCR text
                    rawOCRTextArea.setText(rawOCRText);
                    rawOCRTextArea.setCaretPosition(0);
                    
                    if (records.isEmpty()) {
                         JOptionPane.showMessageDialog(DTRReviewDialog.this, 
                            "No attendance data found.\n\nThis might not be a valid DTR image, or the image quality is too poor.\nCheck the raw OCR text on the right.", 
                            "No Data Detected", JOptionPane.WARNING_MESSAGE);
                    } else {
                        JOptionPane.showMessageDialog(DTRReviewDialog.this,
                            "Successfully extracted " + records.size() + " day(s) of attendance data!",
                            "Extraction Complete",
                            JOptionPane.INFORMATION_MESSAGE);
                    }
                    populateTable(records);
                } catch (IllegalArgumentException e) {
                    rawOCRTextArea.setText(rawOCRText);
                    JOptionPane.showMessageDialog(DTRReviewDialog.this, 
                        "Invalid DTR Image\n\n" + e.getMessage() + "\n\nPlease upload a clear photo of a DTR form.", 
                        "Invalid DTR", JOptionPane.ERROR_MESSAGE);
                } catch (Exception e) {
                    rawOCRTextArea.setText("ERROR: " + e.getMessage());
                    JOptionPane.showMessageDialog(DTRReviewDialog.this, 
                        "Error processing image: " + e.getMessage(), 
                        "Error", JOptionPane.ERROR_MESSAGE);
                }
            }
        };
        
        // Show progress dialog in separate thread
        new Thread(() -> {
            try {
                Thread.sleep(100); // Small delay to let worker start
                progressDialog.setVisible(true);
            } catch (InterruptedException e) {
                e.printStackTrace();
            }
        }).start();
        
        worker.execute();
    }
    
    /**
     * Validate if the image is actually a DTR by checking for key markers
     */
    private boolean validateDTR(String ocrText, List<AttendanceRecord> records) {
        if (ocrText == null || ocrText.trim().isEmpty()) {
            return false;
        }
        
        String text = ocrText.toLowerCase();
        
        // Check for DTR-related keywords
        boolean hasDTRKeywords = text.contains("arrival") || text.contains("departure") || 
                                 text.contains("official") || text.contains("time");
        
        // Check for day numbers (1-31) followed by day names
        boolean hasDayPattern = text.matches(".*\\b[1-9]\\s+(mon|tue|wed|thu|fri|sat|sun).*") ||
                               text.matches(".*\\b[1-3][0-9]\\s+(mon|tue|wed|thu|fri|sat|sun).*");
        
        // Check for time patterns (HH:MM)
        boolean hasTimePattern = text.matches(".*\\d{1,2}[:.;]\\d{2}.*");
        
        // At least one record was extracted
        boolean hasRecords = !records.isEmpty();
        
        return (hasDTRKeywords && hasTimePattern) || (hasDayPattern && hasTimePattern) || hasRecords;
    }

    private void populateTable(List<AttendanceRecord> records) {
        tableModel.setRowCount(0);
        DateTimeFormatter timeFmt = DateTimeFormatter.ofPattern("HH:mm:ss");
        
        for (AttendanceRecord record : records) {
            tableModel.addRow(new Object[]{
                record.getDate(),
                record.getAmArrival() != null ? record.getAmArrival().format(timeFmt) : "",
                record.getAmDeparture() != null ? record.getAmDeparture().format(timeFmt) : "",
                record.getPmArrival() != null ? record.getPmArrival().format(timeFmt) : "",
                record.getPmDeparture() != null ? record.getPmDeparture().format(timeFmt) : ""
            });
        }
    }

    private void saveRecords() {
        // Prompt user for DTR name
        String dtrName = JOptionPane.showInputDialog(
            this,
            "Enter a name for this DTR (e.g., 'December_2025'):",
            "Name DTR",
            JOptionPane.PLAIN_MESSAGE
        );
        
        if (dtrName == null || dtrName.trim().isEmpty()) {
            JOptionPane.showMessageDialog(this, "DTR name cannot be empty!", "Error", JOptionPane.ERROR_MESSAGE);
            return;
        }
        
        // Sanitize filename
        dtrName = dtrName.replaceAll("[^a-zA-Z0-9_-]", "_");
        
        System.out.println("\n🔍 SAVE DEBUG: Extracting records from table...");
        System.out.println("   Table has " + tableModel.getRowCount() + " rows");
        
        List<AttendanceRecord> recordsToSave = new java.util.ArrayList<>();
        
        for (int i = 0; i < tableModel.getRowCount(); i++) {
            try {
                // Get objects directly from table (not as strings!)
                Object dateObj = tableModel.getValueAt(i, 0);
                Object amInObj = tableModel.getValueAt(i, 1);
                Object amOutObj = tableModel.getValueAt(i, 2);
                Object pmInObj = tableModel.getValueAt(i, 3);
                Object pmOutObj = tableModel.getValueAt(i, 4);
                
                // Convert to proper types
                LocalDate date;
                if (dateObj instanceof LocalDate) {
                    date = (LocalDate) dateObj;
                } else if (dateObj instanceof String) {
                    date = LocalDate.parse((String) dateObj);
                } else {
                    throw new IllegalArgumentException("Invalid date type: " + dateObj.getClass());
                }
                
                LocalTime amIn = convertToTime(amInObj);
                LocalTime amOut = convertToTime(amOutObj);
                LocalTime pmIn = convertToTime(pmInObj);
                LocalTime pmOut = convertToTime(pmOutObj);
                
                recordsToSave.add(new AttendanceRecord(date, amIn, amOut, pmIn, pmOut));
                
                if (i < 3) {
                    System.out.println("   ✅ Row " + i + ": " + date + " | AM(" + amIn + "-" + amOut + ") | PM(" + pmIn + "-" + pmOut + ")");
                }
            } catch (Exception e) {
                System.err.println("   ❌ Row " + i + " failed to parse: " + e.getMessage());
            }
        }
        
        if (tableModel.getRowCount() > 3) {
            System.out.println("   ... (" + (tableModel.getRowCount() - 3) + " more rows)");
        }

        System.out.println("\n📊 Total records to save: " + recordsToSave.size());
        
        if (recordsToSave.isEmpty()) {
            JOptionPane.showMessageDialog(this, 
                "No valid records to save! Check the table data.", 
                "Error", 
                JOptionPane.ERROR_MESSAGE);
            return;
        }

        attendanceService.saveRecords(userId, recordsToSave, dtrName);
        JOptionPane.showMessageDialog(this, "DTR '" + dtrName + "' saved successfully!");
        dispose();
    }
    
    private LocalTime convertToTime(Object obj) {
        if (obj == null) return null;
        if (obj instanceof LocalTime) return (LocalTime) obj;
        if (obj instanceof String) {
            String str = (String) obj;
            if (str.isEmpty() || str.equals("--:--:--")) return null;
            return LocalTime.parse(str);
        }
        return null;
    }

    private LocalTime parseTime(String t) {
        if (t == null || t.isEmpty()) return null;
        try { return LocalTime.parse(t); } catch(Exception e) { return null; }
    }
}
