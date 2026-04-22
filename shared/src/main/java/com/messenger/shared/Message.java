package com.messenger.shared;

import java.io.Serializable;
import java.time.LocalDateTime;

public record Message(
    String sender,
    String receiver,
    String text,
    LocalDateTime timestamp,
    MessageType type
) implements Serializable {
    
    public enum MessageType {
        AUTH,           // Authorization request/response
        CHAT,           // Chat message
        BROADCAST,      // Broadcast to all users
        USER_LIST,      // List of online users
        DISCONNECT      // User disconnect notification
    }
    
    public Message(String sender, String receiver, String text, MessageType type) {
        this(sender, receiver, text, LocalDateTime.now(), type);
    }
    
    public static Message createAuthRequest(String username, String password) {
        return new Message(username, "SERVER", username + ":" + password, MessageType.AUTH);
    }
    
    public static Message createAuthResponse(boolean success, String message) {
        return new Message("SERVER", "CLIENT", success + ":" + message, MessageType.AUTH);
    }
    
    public static Message createChatMessage(String sender, String receiver, String text) {
        return new Message(sender, receiver, text, MessageType.CHAT);
    }
    
    public static Message createBroadcast(String sender, String text) {
        return new Message(sender, "ALL", text, MessageType.BROADCAST);
    }
    
    public static Message createUserList(String users) {
        return new Message("SERVER", "CLIENT", users, MessageType.USER_LIST);
    }
    
    public static Message createDisconnect(String username) {
        return new Message(username, "ALL", "User disconnected", MessageType.DISCONNECT);
    }
}
