package com.truesight.gui;

import com.truesight.core.User;
import com.truesight.core.AttendanceRecord;
import com.truesight.core.AttendanceService;
import com.truesight.core.TimeCalculator;
import com.truesight.web.MobileCameraServer;

import javax.swing.*;
import java.awt.*;
import java.io.File;
import java.time.format.DateTimeFormatter;
import java.util.List;

public class DashboardPanel extends JPanel {
    private MainFrame mainFrame;
    private User currentUser;
    private JLabel welcomeLabel;
    private JPanel contentArea;
    private MobileCameraServer cameraServer;
    private JButton serverButton;

    public DashboardPanel(MainFrame mainFrame) {
        this.mainFrame = mainFrame;
        setLayout(new BorderLayout());

        // Sidebar
        JPanel sidebar = new JPanel();
        sidebar.setLayout(new BoxLayout(sidebar, BoxLayout.Y_AXIS));
        sidebar.setBackground(Theme.SIDEBAR);
        sidebar.setPreferredSize(new Dimension(280, 0));
        sidebar.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createMatteBorder(0, 0, 0, 1, Theme.BORDER),
            BorderFactory.createEmptyBorder(30, 25, 30, 25)
        ));

        JLabel brandLabel = new JLabel("TrueSight");
        brandLabel.setFont(new Font("Segoe UI", Font.BOLD, 26));
        brandLabel.setForeground(Theme.WHITE);
        brandLabel.setAlignmentX(Component.LEFT_ALIGNMENT);

        welcomeLabel = new JLabel("Welcome");
        welcomeLabel.setForeground(new Color(0xB0, 0xB0, 0xB0));
        welcomeLabel.setFont(Theme.REGULAR_FONT);
        welcomeLabel.setAlignmentX(Component.LEFT_ALIGNMENT);

        JButton logoutButton = new JButton("Logout");
        logoutButton.setBackground(new Color(0x3A, 0x4A, 0x5C));
        logoutButton.setForeground(Theme.WHITE);
        logoutButton.setFont(Theme.BUTTON_FONT);
        logoutButton.setAlignmentX(Component.LEFT_ALIGNMENT);
        logoutButton.setMaximumSize(new Dimension(230, 42));
        logoutButton.setFocusPainted(false);
        logoutButton.setBorderPainted(false);
        logoutButton.setCursor(new Cursor(Cursor.HAND_CURSOR));
        logoutButton.addActionListener(e -> mainFrame.showPanel("LOGIN"));

        sidebar.add(brandLabel);
        sidebar.add(Box.createRigidArea(new Dimension(0, 30)));
        sidebar.add(welcomeLabel);
        sidebar.add(Box.createVerticalGlue());
        sidebar.add(logoutButton);

        add(sidebar, BorderLayout.WEST);

        // Content Area
        contentArea = new JPanel();
        contentArea.setLayout(new BoxLayout(contentArea, BoxLayout.Y_AXIS));
        contentArea.setBackground(Theme.BACKGROUND);
        contentArea.setBorder(BorderFactory.createEmptyBorder(35, 35, 35, 35));
        
        add(new JScrollPane(contentArea), BorderLayout.CENTER);
    }

    public void setCurrentUser(User user) {
        this.currentUser = user;
        welcomeLabel.setText("Welcome, " + user.getFullName() + " [" + user.getRole() + " - " + user.getDepartment() + "]");
        refreshContent();
    }

    private void refreshContent() {
        contentArea.removeAll();

        // Role-based content
        if ("DEAN".equalsIgnoreCase(currentUser.getRole())) {
            addDeanView();
        } else if ("CHAIRMAN".equalsIgnoreCase(currentUser.getRole())) {
            addChairmanView();
        } else {
            addFacultyView();
        }

        contentArea.revalidate();
        contentArea.repaint();
    }

    private void addFacultyView() {
        JPanel headerPanel = new JPanel(new BorderLayout());
        headerPanel.setBackground(Theme.BACKGROUND);
        headerPanel.setAlignmentX(Component.LEFT_ALIGNMENT);
        headerPanel.setMaximumSize(new Dimension(Integer.MAX_VALUE, 50));
        
        JLabel label = new JLabel("My Daily Time Record (DTR)");
        label.setFont(Theme.SUBHEADER_FONT);
        label.setForeground(Theme.TEXT_PRIMARY);
        
        JPanel buttonGroup = new JPanel(new FlowLayout(FlowLayout.RIGHT, 12, 0));
        buttonGroup.setBackground(Theme.BACKGROUND);
        
        JButton viewSavedButton = new JButton("📁 Saved DTRs");
        viewSavedButton.setFont(Theme.BUTTON_FONT);
        viewSavedButton.setBackground(Theme.SURFACE);
        viewSavedButton.setForeground(Theme.TEXT_PRIMARY);
        viewSavedButton.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(Theme.BORDER, 1, true),
            BorderFactory.createEmptyBorder(10, 20, 10, 20)
        ));
        viewSavedButton.setFocusPainted(false);
        viewSavedButton.setCursor(new Cursor(Cursor.HAND_CURSOR));
        viewSavedButton.addActionListener(this::handleViewSavedDTRs);
        
        JButton calculatorButton = new JButton("🧮 Calculator");
        calculatorButton.setFont(Theme.BUTTON_FONT);
        calculatorButton.setBackground(Theme.SURFACE);
        calculatorButton.setForeground(Theme.TEXT_PRIMARY);
        calculatorButton.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(Theme.BORDER, 1, true),
            BorderFactory.createEmptyBorder(10, 20, 10, 20)
        ));
        calculatorButton.setFocusPainted(false);
        calculatorButton.setCursor(new Cursor(Cursor.HAND_CURSOR));
        calculatorButton.addActionListener(e -> {
            DTRCalculatorDialog dialog = new DTRCalculatorDialog(mainFrame, currentUser.getId());
            dialog.setVisible(true);
        });
        
        serverButton = new JButton("📱 Start Server");
        serverButton.setFont(Theme.BUTTON_FONT);
        serverButton.setBackground(new Color(0x28a745));
        serverButton.setForeground(Color.WHITE);
        serverButton.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(new Color(0x218838), 1, true),
            BorderFactory.createEmptyBorder(10, 20, 10, 20)
        ));
        serverButton.setFocusPainted(false);
        serverButton.setCursor(new Cursor(Cursor.HAND_CURSOR));
        serverButton.addActionListener(this::handleServerToggle);
        
        JButton uploadButton = Theme.createPrimaryButton("📤 Upload DTR");
        uploadButton.setPreferredSize(new Dimension(150, 40));
        uploadButton.addActionListener(this::handleUpload);
        
        buttonGroup.add(viewSavedButton);
        buttonGroup.add(calculatorButton);
        buttonGroup.add(serverButton);
        buttonGroup.add(uploadButton);
        
        headerPanel.add(label, BorderLayout.WEST);
        headerPanel.add(buttonGroup, BorderLayout.EAST);
        
        contentArea.add(headerPanel);
        contentArea.add(Box.createRigidArea(new Dimension(0, 25)));

        // Load actual records from database
        AttendanceService attendanceService = new AttendanceService();
        List<AttendanceRecord> records = attendanceService.getRecords(currentUser.getId());
        
        // Create full month table
        String[] columns = {"Day", "Date", "AM In", "AM Out", "PM In", "PM Out", "Total Hours"};
        Object[][] data = new Object[31][7];
        
        // Initialize with empty data
        for (int i = 0; i < 31; i++) {
            data[i][0] = (i + 1);
            data[i][1] = java.time.LocalDate.now().withDayOfMonth(i + 1).toString();
            data[i][2] = "";
            data[i][3] = "";
            data[i][4] = "";
            data[i][5] = "";
            data[i][6] = "0.0";
        }
        
        // Fill in actual records
        DateTimeFormatter timeFmt = DateTimeFormatter.ofPattern("HH:mm:ss");
        for (AttendanceRecord record : records) {
            int day = record.getDate().getDayOfMonth();
            if (day >= 1 && day <= 31) {
                int index = day - 1;
                data[index][1] = record.getDate().toString();
                data[index][2] = record.getAmArrival() != null ? record.getAmArrival().format(timeFmt) : "";
                data[index][3] = record.getAmDeparture() != null ? record.getAmDeparture().format(timeFmt) : "";
                data[index][4] = record.getPmArrival() != null ? record.getPmArrival().format(timeFmt) : "";
                data[index][5] = record.getPmDeparture() != null ? record.getPmDeparture().format(timeFmt) : "";
                
                // Calculate hours
                double amHours = TimeCalculator.calculateHours(
                    record.getAmArrival(), record.getAmDeparture()
                );
                double pmHours = TimeCalculator.calculateHours(
                    record.getPmArrival(), record.getPmDeparture()
                );
                data[index][6] = String.format("%.2f", amHours + pmHours);
            }
        }
        
        JTable table = new JTable(data, columns);
        table.setFont(Theme.REGULAR_FONT);
        table.setRowHeight(25);
        JScrollPane scrollPane = new JScrollPane(table);
        scrollPane.setAlignmentX(Component.LEFT_ALIGNMENT);
        
        contentArea.add(scrollPane);
        
        contentArea.add(Box.createRigidArea(new Dimension(0, 25)));
        
        JPanel actionButtonsPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 12, 0));
        actionButtonsPanel.setBackground(Theme.BACKGROUND);
        actionButtonsPanel.setAlignmentX(Component.LEFT_ALIGNMENT);
        
        JButton calculateButton = Theme.createPrimaryButton("Calculate Total Hours");
        calculateButton.setPreferredSize(new Dimension(200, 42));
        calculateButton.addActionListener(e -> {
            double total = 0.0;
            for (int i = 0; i < table.getRowCount(); i++) {
                String hoursStr = (String) table.getValueAt(i, 6);
                if (!hoursStr.isEmpty() && !hoursStr.equals("0.0")) {
                    total += Double.parseDouble(hoursStr);
                }
            }
            JOptionPane.showMessageDialog(this, 
                String.format("Total Hours: %.2f", total),
                "Total Hours",
                JOptionPane.INFORMATION_MESSAGE);
        });
        
        JButton scheduleButton = Theme.createSecondaryButton("Manage Schedule");
        scheduleButton.setPreferredSize(new Dimension(180, 42));
        scheduleButton.addActionListener(e -> {
            SchedulePanel schedulePanel = (SchedulePanel) mainFrame.getPanel("SCHEDULE");
            if (schedulePanel != null) {
                schedulePanel.setCurrentUser(currentUser);
                mainFrame.showPanel("SCHEDULE");
            }
        });
        
        actionButtonsPanel.add(calculateButton);
        actionButtonsPanel.add(scheduleButton);
        contentArea.add(actionButtonsPanel);
    }

    private void handleUpload(java.awt.event.ActionEvent e) {
        // First, ask for month/year context
        JDialog monthDialog = new JDialog(mainFrame, "Select DTR Month", true);
        monthDialog.setSize(400, 250);
        monthDialog.setLocationRelativeTo(this);
        monthDialog.setLayout(new BorderLayout());
        monthDialog.getContentPane().setBackground(Theme.BACKGROUND);
        
        JPanel headerPanel = new JPanel();
        headerPanel.setBackground(Theme.PRIMARY);
        headerPanel.setBorder(BorderFactory.createEmptyBorder(20, 25, 20, 25));
        JLabel headerLabel = new JLabel("📅 Which month is this DTR for?");
        headerLabel.setFont(Theme.SUBHEADER_FONT);
        headerLabel.setForeground(Color.WHITE);
        headerPanel.add(headerLabel);
        monthDialog.add(headerPanel, BorderLayout.NORTH);
        
        JPanel contentPanel = new JPanel();
        contentPanel.setLayout(new FlowLayout(FlowLayout.CENTER, 20, 30));
        contentPanel.setBackground(Theme.BACKGROUND);
        
        JLabel monthLabel = new JLabel("Month:");
        monthLabel.setFont(Theme.TITLE_FONT);
        String[] months = {"January", "February", "March", "April", "May", "June",
                          "July", "August", "September", "October", "November", "December"};
        JComboBox<String> monthCombo = new JComboBox<>(months);
        monthCombo.setFont(Theme.REGULAR_FONT);
        monthCombo.setSelectedIndex(java.time.LocalDate.now().getMonthValue() - 1);
        
        JLabel yearLabel = new JLabel("Year:");
        yearLabel.setFont(Theme.TITLE_FONT);
        JSpinner yearSpinner = new JSpinner(new SpinnerNumberModel(
            java.time.LocalDate.now().getYear(), 2020, 2030, 1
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
        okButton.addActionListener(ev -> {
            confirmed[0] = true;
            monthDialog.dispose();
        });
        
        JButton cancelButton = Theme.createSecondaryButton("Cancel");
        cancelButton.setPreferredSize(new Dimension(120, 40));
        cancelButton.addActionListener(ev -> monthDialog.dispose());
        
        buttonPanel.add(okButton);
        buttonPanel.add(cancelButton);
        monthDialog.add(buttonPanel, BorderLayout.SOUTH);
        
        monthDialog.setVisible(true);
        
        if (!confirmed[0]) return;
        
        int selectedMonth = monthCombo.getSelectedIndex() + 1;
        int selectedYear = (Integer) yearSpinner.getValue();
        
        // Now show file chooser
        JFileChooser fileChooser = new JFileChooser();
        fileChooser.setDialogTitle("Select DTR Image");
        int result = fileChooser.showOpenDialog(this);
        if (result == JFileChooser.APPROVE_OPTION) {
            java.io.File selectedFile = fileChooser.getSelectedFile();
            new DTRReviewDialog(mainFrame, selectedFile, currentUser.getId(), selectedYear, selectedMonth).setVisible(true);
            refreshContent();
        }
    }
    
    private void handleViewSavedDTRs(java.awt.event.ActionEvent e) {
        AttendanceService service = new AttendanceService();
        List<String> savedDTRs = service.getSavedDTRs(currentUser.getId());
        
        if (savedDTRs.isEmpty()) {
            JOptionPane.showMessageDialog(this, 
                "No saved DTRs found. Upload a DTR to get started!", 
                "No DTRs", 
                JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        
        // Create dialog to show saved DTRs with clickable list
        JDialog dialog = new JDialog(mainFrame, "Saved DTRs", true);
        dialog.setSize(600, 500);
        dialog.setLocationRelativeTo(this);
        dialog.setLayout(new BorderLayout());
        dialog.getContentPane().setBackground(Theme.BACKGROUND);
        
        JPanel headerPanel = new JPanel();
        headerPanel.setBackground(Theme.PRIMARY);
        headerPanel.setBorder(BorderFactory.createEmptyBorder(20, 25, 20, 25));
        JLabel headerLabel = new JLabel("📋 Your Saved DTRs");
        headerLabel.setFont(Theme.SUBHEADER_FONT);
        headerLabel.setForeground(Theme.WHITE);
        headerPanel.add(headerLabel);
        dialog.add(headerPanel, BorderLayout.NORTH);
        
        // List of DTRs
        DefaultListModel<String> listModel = new DefaultListModel<>();
        for (String dtr : savedDTRs) {
            listModel.addElement(dtr);
        }
        
        JList<String> dtrList = new JList<>(listModel);
        dtrList.setFont(Theme.REGULAR_FONT);
        dtrList.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        dtrList.setCellRenderer(new DefaultListCellRenderer() {
            @Override
            public Component getListCellRendererComponent(JList<?> list, Object value, 
                                                         int index, boolean isSelected, boolean cellHasFocus) {
                JLabel label = (JLabel) super.getListCellRendererComponent(list, value, index, isSelected, cellHasFocus);
                label.setBorder(BorderFactory.createEmptyBorder(10, 15, 10, 15));
                if (isSelected) {
                    label.setBackground(Theme.PRIMARY);
                    label.setForeground(Color.WHITE);
                }
                return label;
            }
        });
        
        JScrollPane scrollPane = new JScrollPane(dtrList);
        scrollPane.setBorder(BorderFactory.createEmptyBorder(20, 25, 20, 25));
        dialog.add(scrollPane, BorderLayout.CENTER);
        
        // Buttons
        JPanel buttonPanel = new JPanel(new FlowLayout(FlowLayout.CENTER, 12, 20));
        buttonPanel.setBackground(Theme.BACKGROUND);
        
        JButton viewButton = Theme.createPrimaryButton("👁️ View DTR");
        viewButton.setPreferredSize(new Dimension(150, 42));
        viewButton.addActionListener(ev -> {
            String selected = dtrList.getSelectedValue();
            if (selected != null) {
                String dtrPath = service.getDTRFilePath(currentUser.getId(), selected);
                dialog.dispose();
                new ViewSavedDTRDialog(mainFrame, currentUser.getId(), dtrPath).setVisible(true);
            } else {
                JOptionPane.showMessageDialog(dialog,
                    "Please select a DTR to view.",
                    "No Selection",
                    JOptionPane.WARNING_MESSAGE);
            }
        });
        
        JButton openFolderButton = Theme.createSecondaryButton("📂 Open Folder");
        openFolderButton.setPreferredSize(new Dimension(150, 42));
        openFolderButton.addActionListener(ev -> {
            try {
                String folderPath = service.getDTRFolderPath(currentUser.getId());
                Desktop.getDesktop().open(new java.io.File(folderPath));
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(dialog, 
                    "Could not open folder: " + ex.getMessage(), 
                    "Error", 
                    JOptionPane.ERROR_MESSAGE);
            }
        });
        
        JButton closeButton = Theme.createSecondaryButton("Close");
        closeButton.setPreferredSize(new Dimension(120, 42));
        closeButton.addActionListener(ev -> dialog.dispose());
        
        buttonPanel.add(viewButton);
        buttonPanel.add(openFolderButton);
        buttonPanel.add(closeButton);
        dialog.add(buttonPanel, BorderLayout.SOUTH);
        
        // Double-click to open
        dtrList.addMouseListener(new java.awt.event.MouseAdapter() {
            public void mouseClicked(java.awt.event.MouseEvent evt) {
                if (evt.getClickCount() == 2) {
                    String selected = dtrList.getSelectedValue();
                    if (selected != null) {
                        String dtrPath = service.getDTRFilePath(currentUser.getId(), selected);
                        dialog.dispose();
                        new ViewSavedDTRDialog(mainFrame, currentUser.getId(), dtrPath).setVisible(true);
                    }
                }
            }
        });
        
        dialog.setVisible(true);
    }

    private void addChairmanView() {
        JLabel label = new JLabel("Department DTRs (" + currentUser.getDepartment() + ")");
        label.setFont(new Font("Segoe UI", Font.BOLD, 18));
        label.setAlignmentX(Component.LEFT_ALIGNMENT);
        contentArea.add(label);
        contentArea.add(Box.createRigidArea(new Dimension(0, 10)));
        contentArea.add(new JLabel("View and sign DTRs for your department faculty."));
        // Add more chairman specific controls here
        addFacultyView(); // Chairman can also see their own
    }

    private void addDeanView() {
        JLabel label = new JLabel("College DTRs (" + currentUser.getDepartment() + ")");
        label.setFont(new Font("Segoe UI", Font.BOLD, 18));
        label.setAlignmentX(Component.LEFT_ALIGNMENT);
        contentArea.add(label);
        contentArea.add(Box.createRigidArea(new Dimension(0, 10)));
        contentArea.add(new JLabel("View all DTRs for the college."));
        // Add dean specific controls
        addFacultyView(); // Dean can also see their own
    }
    
    private void handleServerToggle(java.awt.event.ActionEvent e) {
        if (cameraServer == null || !cameraServer.isRunning()) {
            startMobileCameraServer();
        } else {
            stopMobileCameraServer();
        }
    }
    
    private void startMobileCameraServer() {
        try {
            cameraServer = new MobileCameraServer(8080);
            
            // Listen for uploads and auto-open DTR review dialog
            cameraServer.addUploadListener(imageFile -> {
                SwingUtilities.invokeLater(() -> {
                    // Auto-open DTR review with uploaded image
                    // Get current month/year for auto-preset
                    java.time.LocalDate now = java.time.LocalDate.now();
                    DTRReviewDialog reviewDialog = new DTRReviewDialog(
                        mainFrame, 
                        imageFile, 
                        currentUser.getId(),
                        now.getYear(),
                        now.getMonthValue()
                    );
                    reviewDialog.setVisible(true);
                });
            });
            
            cameraServer.start();
            
            // Update button
            serverButton.setText("📱 Stop Server");
            serverButton.setBackground(new Color(0xdc3545));
            serverButton.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(0xc82333), 1, true),
                BorderFactory.createEmptyBorder(10, 20, 10, 20)
            ));
            
            // Show access URL
            String url = cameraServer.getAccessURL();
            JOptionPane.showMessageDialog(this,
                "📱 Mobile Camera Server Started!\n\n" +
                "Open on your phone:\n" + url + "\n\n" +
                "⚠️ Internet Required for Best OCR Quality\n" +
                "Google Cloud Vision API provides more accurate text recognition.\n" +
                "Tesseract will be used as fallback if offline.\n\n" +
                "Make sure phone and laptop are on same WiFi.",
                "Server Started",
                JOptionPane.INFORMATION_MESSAGE);
                
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this,
                "Failed to start server: " + ex.getMessage(),
                "Error",
                JOptionPane.ERROR_MESSAGE);
            ex.printStackTrace();
        }
    }
    
    private void stopMobileCameraServer() {
        try {
            if (cameraServer != null) {
                cameraServer.stop();
                cameraServer = null;
            }
            
            // Update button
            serverButton.setText("📱 Start Server");
            serverButton.setBackground(new Color(0x28a745));
            serverButton.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(0x218838), 1, true),
                BorderFactory.createEmptyBorder(10, 20, 10, 20)
            ));
            
            JOptionPane.showMessageDialog(this,
                "Mobile Camera Server stopped.",
                "Server Stopped",
                JOptionPane.INFORMATION_MESSAGE);
                
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this,
                "Failed to stop server: " + ex.getMessage(),
                "Error",
                JOptionPane.ERROR_MESSAGE);
        }
    }
}
