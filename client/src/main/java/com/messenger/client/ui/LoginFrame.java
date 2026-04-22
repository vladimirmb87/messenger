package com.messenger.client.ui;

import com.messenger.shared.Message;
import com.messenger.client.network.ClientConnection;
import javax.swing.*;
import java.awt.*;
import java.awt.event.ActionEvent;
import java.awt.event.KeyEvent;
import java.awt.event.KeyListener;

public class LoginFrame extends JFrame {
    private final ClientConnection connection;
    private JTextField usernameField;
    private JPasswordField passwordField;
    private JButton loginButton;
    private JLabel statusLabel;
    private String cachedUserList = null;
    
    public LoginFrame(ClientConnection connection) {
        this.connection = connection;
        initializeUI();
        setupEventHandlers();
    }
    
    private void initializeUI() {
        setTitle("Messenger - Login");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(350, 250);
        setLocationRelativeTo(null);
        setResizable(false);
        
        // Simple layout with FlatLaf dark theme
        setLayout(new java.awt.GridLayout(5, 1, 5, 5));
        
        // Title
        JLabel titleLabel = new JLabel("Messenger", SwingConstants.CENTER);
        titleLabel.setFont(new Font("Arial", Font.BOLD, 20));
        titleLabel.setForeground(new Color(0, 136, 204));
        add(titleLabel);
        
        // Username
        JPanel usernamePanel = new JPanel(new java.awt.FlowLayout());
        usernamePanel.add(new JLabel("Пользователь:"));
        usernameField = new JTextField(15);
        usernamePanel.add(usernameField);
        add(usernamePanel);
        
        // Password
        JPanel passwordPanel = new JPanel(new java.awt.FlowLayout());
        passwordPanel.add(new JLabel("Пароль:"));
        passwordField = new JPasswordField(15);
        passwordPanel.add(passwordField);
        add(passwordPanel);
        
        // Login button
        loginButton = new JButton("вход");
        add(loginButton);
        
        // Status
        statusLabel = new JLabel("", SwingConstants.CENTER);
        statusLabel.setForeground(new Color(255, 100, 100));
        add(statusLabel);
    }
    
    private void setupEventHandlers() {
        loginButton.addActionListener(this::handleLogin);
        
        KeyListener enterKeyListener = new KeyListener() {
            @Override
            public void keyPressed(KeyEvent e) {
                if (e.getKeyCode() == KeyEvent.VK_ENTER) {
                    handleLogin(null);
                }
            }
            
            @Override
            public void keyTyped(KeyEvent e) {}
            
            @Override
            public void keyReleased(KeyEvent e) {}
        };
        
        usernameField.addKeyListener(enterKeyListener);
        passwordField.addKeyListener(enterKeyListener);
    }
    
    private void handleLogin(ActionEvent e) {
        String username = usernameField.getText().trim();
        String password = new String(passwordField.getPassword());
        
        if (username.isEmpty() || password.isEmpty()) {
            showStatus("Введите имя пользователия и пароль");
            return;
        }
        
        loginButton.setEnabled(false);
        showStatus("Connecting...");
        
        SwingWorker<Boolean, Void> worker = new SwingWorker<>() {
            @Override
            protected Boolean doInBackground() {
                if (!connection.isConnected()) {
                    return connection.connect();
                }
                return true;
            }
            
            @Override
            protected void done() {
                try {
                    boolean connected = get();
                    if (connected) {
                        sendAuthRequest(username, password);
                    } else {
                        showStatus("Failed to connect to server");
                        loginButton.setEnabled(true);
                    }
                } catch (Exception ex) {
                    showStatus("Connection error");
                    loginButton.setEnabled(true);
                }
            }
        };
        
        worker.execute();
    }
    
    private void sendAuthRequest(String username, String password) {
        connection.setMessageHandler(message -> {
            SwingUtilities.invokeLater(() -> {
                if (message.type() == Message.MessageType.USER_LIST) {
                    // Cache user list for ChatFrame
                    cachedUserList = message.text();
                } else if (message.type() == Message.MessageType.AUTH) {
                    String response = message.text();
                    if (response.startsWith("true:")) {
                        showStatus("Успешный вход");
                        openChatFrame(username);
                    } else {
                        showStatus(response.substring(6));
                        loginButton.setEnabled(true);
                    }
                }
            });
        });
        
        Message authMessage = Message.createAuthRequest(username, password);

        connection.sendMessage(authMessage);
    }
    
    private void openChatFrame(String username) {
        SwingUtilities.invokeLater(() -> {

            dispose();
            
            ChatFrame chatFrame = new ChatFrame(connection, username, cachedUserList);

            chatFrame.setVisible(true);
            chatFrame.toFront();
            chatFrame.requestFocus();
            chatFrame.setAlwaysOnTop(false);
            chatFrame.repaint();
            chatFrame.revalidate();
        });
    }
    
    private void showStatus(String message) {
        statusLabel.setText(message);
    }
    
    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            ClientConnection connection = new ClientConnection();
            LoginFrame loginFrame = new LoginFrame(connection);
            loginFrame.setVisible(true);
        });
    }
}
