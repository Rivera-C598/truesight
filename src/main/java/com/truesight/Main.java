package com.truesight;

import com.truesight.gui.*;

import javax.swing.*;

public class Main {
    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            MainFrame frame = new MainFrame();
            
            LoginPanel loginPanel = new LoginPanel(frame);
            frame.addPanel(loginPanel, "LOGIN");
            
            DashboardPanel dashboardPanel = new DashboardPanel(frame);
            frame.addPanel(dashboardPanel, "DASHBOARD");

            RegistrationPanel registrationPanel = new RegistrationPanel(frame);
            frame.addPanel(registrationPanel, "REGISTER");

            SchedulePanel schedulePanel = new SchedulePanel(frame);
            frame.addPanel(schedulePanel, "SCHEDULE");

            frame.showPanel("LOGIN");
            frame.setVisible(true);
        });
    }
}
