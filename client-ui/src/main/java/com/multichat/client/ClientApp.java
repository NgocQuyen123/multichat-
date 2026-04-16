package com.multichat.client;

import javax.swing.*;

/**
 * Entry point của Client UI.
 * Khởi động LoginFrame trên Event Dispatch Thread.
 */
public class ClientApp {
    public static void main(String[] args) {
        // Dùng system look and feel để giao diện trông native hơn
        try {
            UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
        } catch (Exception ignored) {}

        SwingUtilities.invokeLater(() -> new LoginFrame().setVisible(true));
    }
}
