package com.truesight.gui;

import com.formdev.flatlaf.FlatDarkLaf;
import javax.swing.*;
import java.awt.*;

public class MainFrame extends JFrame {

    private java.util.Map<String, JPanel> panels = new java.util.HashMap<>();
    private CardLayout cardLayout;
    private JPanel cardPanel;

    public MainFrame() {
        setTitle("TrueSight - Employee DTR System");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setExtendedState(JFrame.MAXIMIZED_BOTH); // Start maximized
        setSize(1024, 768);
        setLocationRelativeTo(null);
        
        // Setup FlatLaf and Theme
        try {
            UIManager.put("Panel.background", Theme.CREAM);
            UIManager.put("Label.foreground", Theme.DARK_GREY);
            UIManager.put("Button.background", Theme.ORANGE);
            UIManager.put("Button.foreground", Theme.WHITE);
            UIManager.put("Button.arc", Theme.ROUNDING);
            UIManager.put("TextField.background", Theme.WHITE);
            UIManager.put("TextField.foreground", Theme.DARK_GREY);
            UIManager.put("TextField.arc", Theme.ROUNDING);
            UIManager.put("PasswordField.background", Theme.WHITE);
            UIManager.put("PasswordField.foreground", Theme.DARK_GREY);
            UIManager.put("PasswordField.arc", Theme.ROUNDING);
            
            UIManager.setLookAndFeel(new FlatDarkLaf());
            // Override FlatLaf defaults where needed after init if necessary, 
            // but putting before usually works for basic properties. 
            // However, FlatLaf might override some, so let's enforce specific backgrounds on panels manually if needed.
        } catch (Exception ex) {
            System.err.println("Failed to initialize LaF");
        }

        // Main Layout
        cardLayout = new CardLayout();
        cardPanel = new JPanel(cardLayout);
        
        add(cardPanel);
    }

    public void showPanel(String name) {
        cardLayout.show(cardPanel, name);
    }

    public void addPanel(JPanel panel, String name) {
        panels.put(name, panel);
        cardPanel.add(panel, name);
    }

    public JPanel getPanel(String name) {
        return panels.get(name);
    }


}
