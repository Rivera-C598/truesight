package com.truesight.gui;

import com.truesight.core.AuthService;
import com.truesight.core.User;

import javax.swing.*;
import java.awt.*;
import java.awt.event.ActionEvent;

public class RegistrationPanel extends JPanel {
    private MainFrame mainFrame;
    private AuthService authService;
    private JTextField empIdField;
    private JPasswordField passwordField;
    private JTextField firstNameField;
    private JTextField lastNameField;
    private JComboBox<String> roleCombo;
    private JComboBox<String> deptCombo;
    private JLabel messageLabel;

    public RegistrationPanel(MainFrame mainFrame) {
        this.mainFrame = mainFrame;
        this.authService = new AuthService();

        setLayout(new GridBagLayout());
        setBackground(Theme.BACKGROUND);

        JPanel card = Theme.createCard();
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
        card.setBorder(BorderFactory.createEmptyBorder(40, 50, 40, 50));

        JLabel titleLabel = new JLabel("Create Account");
        titleLabel.setFont(Theme.HEADER_FONT);
        titleLabel.setForeground(Theme.TEXT_PRIMARY);
        titleLabel.setAlignmentX(Component.CENTER_ALIGNMENT);

        JLabel subtitleLabel = new JLabel("Register your TrueSight account");
        subtitleLabel.setFont(Theme.REGULAR_FONT);
        subtitleLabel.setForeground(Theme.TEXT_SECONDARY);
        subtitleLabel.setAlignmentX(Component.CENTER_ALIGNMENT);

        // Fields
        empIdField = new JTextField(20);
        empIdField.setFont(Theme.REGULAR_FONT);
        empIdField.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(Theme.BORDER, 1, true),
            BorderFactory.createEmptyBorder(8, 12, 8, 12)
        ));
        
        passwordField = new JPasswordField(20);
        passwordField.setFont(Theme.REGULAR_FONT);
        passwordField.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(Theme.BORDER, 1, true),
            BorderFactory.createEmptyBorder(8, 12, 8, 12)
        ));
        
        firstNameField = new JTextField(20);
        firstNameField.setFont(Theme.REGULAR_FONT);
        firstNameField.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(Theme.BORDER, 1, true),
            BorderFactory.createEmptyBorder(8, 12, 8, 12)
        ));
        
        lastNameField = new JTextField(20);
        lastNameField.setFont(Theme.REGULAR_FONT);
        lastNameField.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(Theme.BORDER, 1, true),
            BorderFactory.createEmptyBorder(8, 12, 8, 12)
        ));
        
        String[] roles = {"FACULTY", "CHAIRMAN", "DEAN"};
        roleCombo = new JComboBox<>(roles);
        roleCombo.setFont(Theme.REGULAR_FONT);
        roleCombo.setBorder(BorderFactory.createEmptyBorder(4, 8, 4, 8));
        roleCombo.setBackground(Theme.SURFACE);
        
        String[] depts = {"COT", "CME", "COE", "CEAS"};
        deptCombo = new JComboBox<>(depts);
        deptCombo.setFont(Theme.REGULAR_FONT);
        deptCombo.setBorder(BorderFactory.createEmptyBorder(4, 8, 4, 8));
        deptCombo.setBackground(Theme.SURFACE);

        JButton registerButton = Theme.createPrimaryButton("REGISTER");
        registerButton.setAlignmentX(Component.CENTER_ALIGNMENT);
        registerButton.setMaximumSize(new Dimension(400, 42));

        registerButton.addActionListener(this::handleRegister);

        JButton backButton = new JButton("← Back to Login");
        backButton.setFont(Theme.REGULAR_FONT);
        backButton.setForeground(Theme.PRIMARY);
        backButton.setContentAreaFilled(false);
        backButton.setBorderPainted(false);
        backButton.setAlignmentX(Component.CENTER_ALIGNMENT);
        backButton.setCursor(new Cursor(Cursor.HAND_CURSOR));
        backButton.addActionListener(e -> mainFrame.showPanel("LOGIN"));

        messageLabel = new JLabel(" ");
        messageLabel.setFont(Theme.REGULAR_FONT);
        messageLabel.setAlignmentX(Component.CENTER_ALIGNMENT);

        // Layout
        card.add(titleLabel);
        card.add(Box.createRigidArea(new Dimension(0, 8)));
        card.add(subtitleLabel);
        card.add(Box.createRigidArea(new Dimension(0, 30)));
        card.add(createLabeledField("Employee ID:", empIdField));
        card.add(Box.createRigidArea(new Dimension(0, 15)));
        card.add(createLabeledField("Password:", passwordField));
        card.add(Box.createRigidArea(new Dimension(0, 15)));
        card.add(createLabeledField("First Name:", firstNameField));
        card.add(Box.createRigidArea(new Dimension(0, 15)));
        card.add(createLabeledField("Last Name:", lastNameField));
        card.add(Box.createRigidArea(new Dimension(0, 15)));
        card.add(createLabeledField("Role:", roleCombo));
        card.add(Box.createRigidArea(new Dimension(0, 15)));
        card.add(createLabeledField("Department:", deptCombo));
        card.add(Box.createRigidArea(new Dimension(0, 30)));
        card.add(registerButton);
        card.add(Box.createRigidArea(new Dimension(0, 15)));
        card.add(messageLabel);
        card.add(Box.createRigidArea(new Dimension(0, 10)));
        card.add(backButton);
        
        add(card);
    }

    private JPanel createLabeledField(String labelText, JComponent field) {
        JPanel panel = new JPanel();
        panel.setLayout(new BoxLayout(panel, BoxLayout.Y_AXIS));
        panel.setBackground(Theme.SURFACE);
        panel.setAlignmentX(Component.CENTER_ALIGNMENT);
        panel.setMaximumSize(new Dimension(400, 65));
        
        JLabel label = new JLabel(labelText);
        label.setFont(Theme.SMALL_FONT);
        label.setForeground(Theme.TEXT_SECONDARY);
        label.setAlignmentX(Component.LEFT_ALIGNMENT);
        
        field.setMaximumSize(new Dimension(400, 40));
        field.setAlignmentX(Component.LEFT_ALIGNMENT);
        
        panel.add(label);
        panel.add(Box.createRigidArea(new Dimension(0, 5)));
        panel.add(field);
        return panel;
    }

    private void handleRegister(ActionEvent e) {
        String empId = empIdField.getText();
        String password = new String(passwordField.getPassword());
        String firstName = firstNameField.getText();
        String lastName = lastNameField.getText();
        String role = (String) roleCombo.getSelectedItem();
        String dept = (String) deptCombo.getSelectedItem();

        if (empId.isEmpty() || password.isEmpty() || firstName.isEmpty() || lastName.isEmpty()) {
            messageLabel.setText("⚠️ All fields are required.");
            messageLabel.setForeground(Theme.ACCENT);
            return;
        }

        User newUser = new User(empId, null, firstName, lastName, role, dept);
        if (authService.register(newUser, password)) {
            messageLabel.setText("✅ Registration successful!");
            messageLabel.setForeground(Theme.PRIMARY);
            // Clear fields
            empIdField.setText("");
            passwordField.setText("");
            firstNameField.setText("");
            lastNameField.setText("");
        } else {
            messageLabel.setText("❌ Registration failed. ID might exist.");
            messageLabel.setForeground(Theme.ACCENT);
        }
    }
}
