package com.truesight.gui;

import javax.swing.*;
import javax.swing.border.*;
import java.awt.*;

public class Theme {
    // Modern Color Palette
    public static final Color BACKGROUND = new Color(0xF5, 0xF7, 0xFA);      // Light blue-grey background
    public static final Color SURFACE = new Color(0xFF, 0xFF, 0xFF);        // Pure white for cards
    public static final Color PRIMARY = new Color(0x00, 0x7A, 0xFF);        // Modern blue
    public static final Color PRIMARY_DARK = new Color(0x00, 0x5E, 0xCC);   // Darker blue for hover
    public static final Color ACCENT = new Color(0xFF, 0x6B, 0x35);         // Vibrant orange accent
    public static final Color TEXT_PRIMARY = new Color(0x1A, 0x1A, 0x1A);   // Almost black
    public static final Color TEXT_SECONDARY = new Color(0x64, 0x64, 0x64); // Medium grey
    public static final Color TEXT_HINT = new Color(0x9E, 0x9E, 0x9E);      // Light grey
    public static final Color SUCCESS = new Color(0x00, 0xC8, 0x53);        // Green
    public static final Color ERROR = new Color(0xFF, 0x3B, 0x30);          // Red
    public static final Color WARNING = new Color(0xFF, 0x9F, 0x0A);        // Amber
    public static final Color BORDER = new Color(0xE0, 0xE0, 0xE0);         // Light border
    public static final Color SIDEBAR = new Color(0x2C, 0x3E, 0x50);        // Dark blue-grey
    
    // Legacy colors for compatibility
    public static final Color CREAM = BACKGROUND;
    public static final Color GOLD = SURFACE;
    public static final Color ORANGE = ACCENT;
    public static final Color DARK_GREY = TEXT_PRIMARY;
    public static final Color WHITE = Color.WHITE;

    // Modern Typography
    public static final Font HEADER_FONT = new Font("Segoe UI", Font.BOLD, 28);
    public static final Font SUBHEADER_FONT = new Font("Segoe UI", Font.BOLD, 20);
    public static final Font TITLE_FONT = new Font("Segoe UI", Font.BOLD, 16);
    public static final Font REGULAR_FONT = new Font("Segoe UI", Font.PLAIN, 14);
    public static final Font BUTTON_FONT = new Font("Segoe UI Semibold", Font.PLAIN, 14);
    public static final Font SMALL_FONT = new Font("Segoe UI", Font.PLAIN, 12);

    // Component Styles
    public static final int ROUNDING = 12;
    public static final int SMALL_ROUNDING = 8;
    public static final int LARGE_ROUNDING = 16;
    public static final int PADDING = 20;
    public static final int SMALL_PADDING = 12;
    public static final int LARGE_PADDING = 30;
    
    /**
     * Create a modern button with primary styling
     */
    public static JButton createPrimaryButton(String text) {
        JButton button = new JButton(text);
        button.setFont(BUTTON_FONT);
        button.setBackground(PRIMARY);
        button.setForeground(WHITE);
        button.setFocusPainted(false);
        button.setBorderPainted(false);
        button.setCursor(new Cursor(Cursor.HAND_CURSOR));
        button.setOpaque(true);
        
        // Hover effect
        button.addMouseListener(new java.awt.event.MouseAdapter() {
            public void mouseEntered(java.awt.event.MouseEvent evt) {
                button.setBackground(PRIMARY_DARK);
            }
            public void mouseExited(java.awt.event.MouseEvent evt) {
                button.setBackground(PRIMARY);
            }
        });
        
        return button;
    }
    
    /**
     * Create a modern button with accent styling
     */
    public static JButton createAccentButton(String text) {
        JButton button = new JButton(text);
        button.setFont(BUTTON_FONT);
        button.setBackground(ACCENT);
        button.setForeground(WHITE);
        button.setFocusPainted(false);
        button.setBorderPainted(false);
        button.setCursor(new Cursor(Cursor.HAND_CURSOR));
        button.setOpaque(true);
        
        return button;
    }
    
    /**
     * Create a secondary/outline button
     */
    public static JButton createSecondaryButton(String text) {
        JButton button = new JButton(text);
        button.setFont(BUTTON_FONT);
        button.setBackground(SURFACE);
        button.setForeground(PRIMARY);
        button.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(PRIMARY, 2, true),
            BorderFactory.createEmptyBorder(8, 20, 8, 20)
        ));
        button.setFocusPainted(false);
        button.setCursor(new Cursor(Cursor.HAND_CURSOR));
        
        return button;
    }
    
    /**
     * Create a modern text field with placeholder
     */
    public static JTextField createTextField(String placeholder) {
        JTextField field = new JTextField();
        field.setFont(REGULAR_FONT);
        field.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(BORDER, 1, true),
            BorderFactory.createEmptyBorder(10, 15, 10, 15)
        ));
        
        // Placeholder effect
        field.setForeground(TEXT_HINT);
        field.setText(placeholder);
        field.addFocusListener(new java.awt.event.FocusAdapter() {
            public void focusGained(java.awt.event.FocusEvent evt) {
                if (field.getText().equals(placeholder)) {
                    field.setText("");
                    field.setForeground(TEXT_PRIMARY);
                }
            }
            public void focusLost(java.awt.event.FocusEvent evt) {
                if (field.getText().isEmpty()) {
                    field.setForeground(TEXT_HINT);
                    field.setText(placeholder);
                }
            }
        });
        
        return field;
    }
    
    /**
     * Create a card panel with shadow effect
     */
    public static JPanel createCard() {
        JPanel card = new JPanel();
        card.setBackground(SURFACE);
        card.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(BORDER, 1, true),
            BorderFactory.createEmptyBorder(PADDING, PADDING, PADDING, PADDING)
        ));
        return card;
    }
    
    /**
     * Create a section header label
     */
    public static JLabel createSectionHeader(String text) {
        JLabel label = new JLabel(text);
        label.setFont(SUBHEADER_FONT);
        label.setForeground(TEXT_PRIMARY);
        return label;
    }
}
