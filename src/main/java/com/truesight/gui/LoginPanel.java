package com.truesight.gui;

import com.truesight.core.AuthService;
import com.truesight.core.User;

import javax.swing.*;
import java.awt.*;
import java.awt.event.ActionEvent;

public class LoginPanel extends JPanel {
    private MainFrame mainFrame;
    private AuthService authService;
    private JTextField empIdField;
    private JPasswordField passwordField;
    private JLabel errorLabel;

    public LoginPanel(MainFrame mainFrame) {
        this.mainFrame = mainFrame;
        this.authService = new AuthService();
        
        setLayout(new GridBagLayout()); // Centered layout
        setBackground(Theme.BACKGROUND);

        JPanel card = new JPanel();
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
        card.setBackground(Theme.SURFACE);
        card.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(Theme.BORDER, 1, true),
            BorderFactory.createEmptyBorder(50, 70, 50, 70)
        ));
        
        // Add subtle shadow effect (visual only)
        card.setPreferredSize(new Dimension(450, 600));

        // Title
        JLabel titleLabel = new JLabel("TrueSight");
        titleLabel.setFont(Theme.HEADER_FONT);
        titleLabel.setForeground(Theme.PRIMARY);
        titleLabel.setAlignmentX(Component.CENTER_ALIGNMENT);
        
        JLabel subtitleLabel = new JLabel("Employee DTR System");
        subtitleLabel.setFont(Theme.REGULAR_FONT);
        subtitleLabel.setForeground(Theme.TEXT_SECONDARY);
        subtitleLabel.setAlignmentX(Component.CENTER_ALIGNMENT);

        // Fields
        empIdField = new JTextField(15);
        empIdField.setMaximumSize(new Dimension(300, 45));
        empIdField.setFont(Theme.REGULAR_FONT);
        empIdField.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(Theme.BORDER, 1, true),
            BorderFactory.createEmptyBorder(12, 15, 12, 15)
        ));
        
        passwordField = new JPasswordField(15);
        passwordField.setMaximumSize(new Dimension(300, 45));
        passwordField.setFont(Theme.REGULAR_FONT);
        passwordField.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(Theme.BORDER, 1, true),
            BorderFactory.createEmptyBorder(12, 15, 12, 15)
        ));

        JButton loginButton = Theme.createPrimaryButton("LOGIN");
        loginButton.setMaximumSize(new Dimension(300, 45));
        loginButton.setAlignmentX(Component.CENTER_ALIGNMENT);
        loginButton.addActionListener(this::handleLogin);

        JButton registerButton = new JButton("Create Account");
        registerButton.setFont(Theme.REGULAR_FONT);
        registerButton.setForeground(Theme.PRIMARY);
        registerButton.setContentAreaFilled(false);
        registerButton.setBorderPainted(false);
        registerButton.setAlignmentX(Component.CENTER_ALIGNMENT);
        registerButton.setCursor(new Cursor(Cursor.HAND_CURSOR));
        registerButton.addActionListener(e -> mainFrame.showPanel("REGISTER"));

        errorLabel = new JLabel(" ");
        errorLabel.setFont(Theme.SMALL_FONT);
        errorLabel.setForeground(Theme.ERROR);
        errorLabel.setAlignmentX(Component.CENTER_ALIGNMENT);

        // Add components to card
        card.add(titleLabel);
        card.add(subtitleLabel);
        card.add(Box.createRigidArea(new Dimension(0, 30)));
        card.add(createLabeledField("Employee ID", empIdField));
        card.add(Box.createRigidArea(new Dimension(0, 15)));
        card.add(createLabeledField("Password", passwordField));
        card.add(Box.createRigidArea(new Dimension(0, 25)));
        card.add(loginButton);
        card.add(Box.createRigidArea(new Dimension(0, 10)));
        card.add(registerButton);
        card.add(Box.createRigidArea(new Dimension(0, 10)));
        card.add(errorLabel);

        add(card);
    }

    private JPanel createLabeledField(String labelText, JComponent field) {
        JPanel panel = new JPanel();
        panel.setLayout(new BoxLayout(panel, BoxLayout.Y_AXIS));
        panel.setBackground(Theme.SURFACE); // Match card background
        panel.setAlignmentX(Component.CENTER_ALIGNMENT);
        panel.setMaximumSize(new Dimension(300, 75));
        
        JLabel label = new JLabel(labelText);
        label.setFont(Theme.TITLE_FONT);
        label.setForeground(Theme.TEXT_PRIMARY);
        label.setAlignmentX(Component.LEFT_ALIGNMENT);
        
        field.setAlignmentX(Component.LEFT_ALIGNMENT);
        
        panel.add(label);
        panel.add(Box.createRigidArea(new Dimension(0, 5)));
        panel.add(field);
        return panel;
    }

    private void handleLogin(ActionEvent e) {
        String empId = empIdField.getText();
        String password = new String(passwordField.getPassword());

        User user = authService.login(empId, password);
        if (user != null) {
            DashboardPanel dashboard = (DashboardPanel) mainFrame.getPanel("DASHBOARD");
            if (dashboard != null) {
                dashboard.setCurrentUser(user);
                mainFrame.showPanel("DASHBOARD");
            }
        } else {
            errorLabel.setText("Invalid credentials");
        }
    }
}
