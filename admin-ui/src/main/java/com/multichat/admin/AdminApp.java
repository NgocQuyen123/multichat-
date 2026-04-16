package com.multichat.admin;

import javax.swing.*;

/**
 * Entry point của Admin UI.
 */
public class AdminApp {
    public static void main(String[] args) {
        try {
            UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
        } catch (Exception ignored) {}

        SwingUtilities.invokeLater(() -> new AdminLoginFrame().setVisible(true));
    }
}
