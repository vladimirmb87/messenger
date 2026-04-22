package com.messenger.client.ui;

import com.messenger.shared.Message;
import com.messenger.client.network.ClientConnection;
import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

public class ChatFrame extends JFrame {
    private final ClientConnection connection;
    private final String currentUsername;
    
    private JTextArea messageArea;
    private JTextField messageField;
    private JButton sendButton;
    private JLabel statusLabel;
    private JList<String> chatList;
    private JLabel chatTitleLabel;
    private String selectedChat = null;
    
    private final List<String> onlineUsers = new ArrayList<>();
    private final DateTimeFormatter timeFormatter = DateTimeFormatter.ofPattern("HH:mm");
    
    public ChatFrame(ClientConnection connection, String username, String cachedUserList) {
        System.out.println("Creating ChatFrame for user: " + username);
        this.connection = connection;
        this.currentUsername = username;
        
        initializeUI();

        if (cachedUserList != null && !cachedUserList.isEmpty()) {
            System.out.println("Processing cached user list: " + cachedUserList);
            updateUserList(cachedUserList);
        }
        
        setupEventHandlers();
        setupMessageHandler();
        System.out.println("ChatFrame created and initialized");
    }
    
    private void initializeUI() {
        System.out.println("Initializing UI for ChatFrame");
        setTitle("Messenger - " + currentUsername);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(900, 600);
        setLocation(100, 100);
        
        // Dark тема FlatLaf
        setBackground(new Color(43, 43, 43));
        
        // Telegram стиль
        JSplitPane splitPane = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT);
        splitPane.setDividerLocation(250);
        splitPane.setResizeWeight(0.25);
        

        JPanel leftPanel = new JPanel(new BorderLayout());
        leftPanel.setBackground(new Color(36, 37, 40));
        leftPanel.setPreferredSize(new Dimension(250, 600));

        JLabel chatListHeader = new JLabel("Chats");
        chatListHeader.setForeground(Color.WHITE);
        chatListHeader.setFont(new Font("Arial", Font.BOLD, 16));
        chatListHeader.setBorder(BorderFactory.createEmptyBorder(10, 15, 10, 10));
        leftPanel.add(chatListHeader, BorderLayout.NORTH);

        chatList = new JList<>();
        chatList.setBackground(new Color(36, 37, 40));
        chatList.setForeground(Color.WHITE);
        chatList.setSelectionBackground(new Color(50, 120, 200));
        chatList.setSelectionForeground(Color.WHITE);
        chatList.setCellRenderer(new ChatListRenderer());
        chatList.setModel(new DefaultListModel<>());
        
        JScrollPane chatListScrollPane = new JScrollPane(chatList);
        chatListScrollPane.setBorder(null);
        leftPanel.add(chatListScrollPane, BorderLayout.CENTER);
        

        JPanel rightPanel = new JPanel(new BorderLayout());
        rightPanel.setBackground(new Color(43, 43, 43));
        

        JPanel chatHeader = new JPanel(new BorderLayout());
        chatHeader.setBackground(new Color(36, 37, 40));
        chatHeader.setBorder(BorderFactory.createEmptyBorder(10, 15, 10, 15));
        chatHeader.setPreferredSize(new Dimension(0, 50));
        
        chatTitleLabel = new JLabel("Select a chat");
        chatTitleLabel.setForeground(Color.WHITE);
        chatTitleLabel.setFont(new Font("Arial", Font.BOLD, 16));
        chatHeader.add(chatTitleLabel, BorderLayout.WEST);
        
        rightPanel.add(chatHeader, BorderLayout.NORTH);

        messageArea = new JTextArea();
        messageArea.setBackground(new Color(43, 43, 43));
        messageArea.setForeground(Color.WHITE);
        messageArea.setEditable(false);
        messageArea.setLineWrap(true);
        messageArea.setWrapStyleWord(true);
        messageArea.setFont(new Font("Arial", Font.PLAIN, 14));
        messageArea.setBorder(BorderFactory.createEmptyBorder(10, 15, 10, 15));
        
        JScrollPane messageScrollPane = new JScrollPane(messageArea);
        messageScrollPane.setBorder(null);
        messageScrollPane.getVerticalScrollBar().setUnitIncrement(16);
        rightPanel.add(messageScrollPane, BorderLayout.CENTER);

        JPanel inputPanel = new JPanel(new java.awt.FlowLayout(java.awt.FlowLayout.LEFT));
        inputPanel.setBackground(new Color(36, 37, 40));
        inputPanel.setBorder(BorderFactory.createEmptyBorder(10, 15, 10, 15));
        
        messageField = new JTextField(30);
        messageField.setBackground(new Color(50, 51, 54));
        messageField.setForeground(Color.WHITE);
        messageField.setCaretColor(Color.WHITE);
        messageField.setBorder(BorderFactory.createEmptyBorder(8, 12, 8, 12));
        messageField.setFont(new Font("Arial", Font.PLAIN, 14));
        
        sendButton = new JButton("Send");
        sendButton.setBackground(new Color(50, 120, 200));
        sendButton.setForeground(Color.WHITE);
        sendButton.setFont(new Font("Arial", Font.BOLD, 13));
        sendButton.setFocusPainted(false);
        sendButton.setBorder(BorderFactory.createEmptyBorder(8, 15, 8, 15));
        
        inputPanel.add(messageField);
        inputPanel.add(sendButton);
        
        rightPanel.add(inputPanel, BorderLayout.SOUTH);

        statusLabel = new JLabel("Connected");
        statusLabel.setForeground(new Color(120, 200, 120));
        statusLabel.setFont(new Font("Arial", Font.PLAIN, 11));
        statusLabel.setBorder(BorderFactory.createEmptyBorder(5, 15, 5, 15));

        splitPane.setLeftComponent(leftPanel);
        splitPane.setRightComponent(rightPanel);
        
        add(splitPane);
        

        addSystemMessage("Привет! ты присоеденился к Телечату " + currentUsername);
        addSystemMessage("Выбери пользователя из списка и начни чат");

    }
    
    private void setupEventHandlers() {
        sendButton.addActionListener(e -> sendMessage());
        
        messageField.addActionListener(e -> sendMessage());
        

        chatList.addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                String selected = chatList.getSelectedValue();
                if (selected != null) {
                    selectedChat = selected;
                    chatTitleLabel.setText(selected.equals("ALL") ? "Broadcast" : selected);
                    messageArea.setText("");
                    addSystemMessage("Now chatting with: " + selected);
                }
            }
        });
        

        addWindowListener(new java.awt.event.WindowAdapter() {
            @Override
            public void windowClosing(java.awt.event.WindowEvent windowEvent) {
                connection.disconnect();
                System.exit(0);
            }
        });
    }
    
    private void setupMessageHandler() {
        connection.setMessageHandler(message -> SwingUtilities.invokeLater(() -> {
            System.out.println("Received message: " + message.type() + " from " + message.sender());
            switch (message.type()) {
                case CHAT:
                case BROADCAST:
                    addChatMessage(message.sender(), message.text(), message.timestamp());
                    break;
                case USER_LIST:
                    System.out.println("Updating user list: " + message.text());
                    updateUserList(message.text());
                    break;
                case DISCONNECT:
                    addSystemMessage(message.sender() + " disconnected");
                    break;
            }
        }));
    }
    
    private void sendMessage() {
        String text = messageField.getText().trim();
        if (text.isEmpty()) {
            return;
        }

        String receiver = chatList.getSelectedValue();
        if (receiver == null) {
            receiver = "ALL";
        }
        

        chatTitleLabel.setText(receiver.equals("ALL") ? "Broadcast" : receiver);

        addChatMessage(currentUsername, text, java.time.LocalDateTime.now());
        
        Message message;
        if ("ALL".equals(receiver)) {
            message = Message.createBroadcast(currentUsername, text);
        } else {
            message = Message.createChatMessage(currentUsername, receiver, text);
        }
        
        connection.sendMessage(message);
        messageField.setText("");
        messageField.requestFocus();
    }
    
    private void addChatMessage(String sender, String text, java.time.LocalDateTime timestamp) {
        String time = timestamp.format(timeFormatter);
        String formattedMessage;
        
        if (sender.equals(currentUsername)) {
            formattedMessage = String.format("[%s] %s: %s", time, "You", text);
        } else {
            formattedMessage = String.format("[%s] %s: %s", time, sender, text);
        }
        
        appendMessage(formattedMessage, sender.equals(currentUsername) ? new Color(0, 136, 204) : Color.WHITE);
    }
    
    private void addSystemMessage(String text) {
        System.out.println("Adding system message: " + text);
        appendMessage(text, Color.GRAY);
    }
    
    private void appendMessage(String text, Color color) {

        messageArea.setForeground(color);
        messageArea.append(text + "\n");

        messageArea.setCaretPosition(messageArea.getDocument().getLength());
    }
    
    private void updateUserList(String usersString) {
        System.out.println("Список пользователей обновлен: " + usersString);
        String[] users = usersString.split(",");
        onlineUsers.clear();
        
        DefaultListModel<String> model = (DefaultListModel<String>) chatList.getModel();
        model.clear();
        

        model.addElement("ВСЕМ");

        for (String user : users) {
            if (!user.equals(currentUsername) && !user.isEmpty()) {
                onlineUsers.add(user);
                model.addElement(user);
                System.out.println("Добавлен пользователь: " + user);
            }
        }
        
        statusLabel.setText("Подключен - пользователей Online: " + onlineUsers.size());

    }

    private static class ChatListRenderer extends DefaultListCellRenderer {
        @Override
        public Component getListCellRendererComponent(JList<?> list, Object value, int index, boolean isSelected, boolean cellHasFocus) {
            super.getListCellRendererComponent(list, value, index, isSelected, cellHasFocus);
            setOpaque(true);
            setBorder(BorderFactory.createEmptyBorder(8, 15, 8, 15));
            return this;
        }
    }
    
//    public static void main(String[] args) {
//        // For testing
//    }
}
