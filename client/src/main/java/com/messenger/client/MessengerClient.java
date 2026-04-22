package com.messenger.client;

import com.messenger.client.network.ClientConnection;
import com.messenger.client.ui.LoginFrame;
import javax.swing.*;

public class MessengerClient {
    public static void main(String[] args) {

        try {
            UIManager.setLookAndFeel("com.formdev.flatlaf.FlatDarkLaf");
        } catch (Exception ex) {
            System.err.println("Failed to set FlatLaf look and feel: " + ex.getMessage());
            try {
                UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
            } catch (Exception e) {
                System.err.println("Failed to set fallback look and feel");
            }
        }

        SwingUtilities.invokeLater(() -> {
            ClientConnection connection = new ClientConnection();
            LoginFrame loginFrame = new LoginFrame(connection);
            loginFrame.setVisible(true);
        });
    }
}
