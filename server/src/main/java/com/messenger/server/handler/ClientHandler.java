package com.messenger.server.handler;

import com.messenger.server.MessengerServer;
import com.messenger.server.auth.AuthService;
import com.messenger.shared.Message;
import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.net.Socket;

public class ClientHandler implements Runnable {
    private final Socket clientSocket;
    private final MessengerServer server;
    private ObjectInputStream input;
    private ObjectOutputStream output;
    private String username;
    private boolean authenticated = false;
    
    public ClientHandler(Socket socket, MessengerServer server) {
        this.clientSocket = socket;
        this.server = server;
    }
    
    @Override
    public void run() {
        try {
            setupStreams();
            handleClient();
        } catch (IOException e) {
            System.err.println("Client handler error: " + e.getMessage());
        } finally {
            close();
        }
    }
    
    private void setupStreams() throws IOException {
        output = new ObjectOutputStream(clientSocket.getOutputStream());
        input = new ObjectInputStream(clientSocket.getInputStream());
    }
    
    private void handleClient() throws IOException {
        while (!clientSocket.isClosed()) {
            try {
                Message message = (Message) input.readObject();
                processMessage(message);
            } catch (ClassNotFoundException e) {
                System.err.println("Invalid message format: " + e.getMessage());
                break;
            } catch (IOException e) {
                if (!clientSocket.isClosed()) {
                    System.err.println("Connection error: " + e.getMessage());
                }
                break;
            }
        }
    }
    
    private void processMessage(Message message) {
        switch (message.type()) {
            case AUTH:
                handleAuthentication(message);
                break;
            case CHAT:
                handleChatMessage(message);
                break;
            case BROADCAST:
                handleBroadcast(message);
                break;
            default:
                System.err.println("Unknown message type: " + message.type());
        }
    }
    
    private void handleAuthentication(Message message) {
        String[] credentials = message.text().split(":");
        if (credentials.length == 2) {
            String username = credentials[0];
            String password = credentials[1];
            
            if (AuthService.authenticate(username, password)) {
                this.username = username;
                this.authenticated = true;
                
                System.out.println("Authenticating user: " + username);
                server.addAuthenticatedClient(username, this);
                
                Message response = Message.createAuthResponse(true, "Authentication successful");
                sendMessage(response);
                
                System.out.println("User authenticated: " + username);
            } else {
                Message response = Message.createAuthResponse(false, "Invalid username or password");
                sendMessage(response);
            }
        } else {
            Message response = Message.createAuthResponse(false, "Invalid authentication format");
            sendMessage(response);
        }
    }
    
    private void handleChatMessage(Message message) {
        if (!authenticated) {
            Message error = Message.createAuthResponse(false, "Not authenticated");
            sendMessage(error);
            return;
        }
        
        if ("ВСЕМ".equals(message.receiver())) {
            server.broadcastMessage(message, this);
        } else {
            server.sendPrivateMessage(message);
        }
    }
    
    private void handleBroadcast(Message message) {
        if (!authenticated) {
            Message error = Message.createAuthResponse(false, "Not authenticated");
            sendMessage(error);
            return;
        }
        
        server.broadcastMessage(message, this);
    }
    
    public void sendMessage(Message message) {
        try {
            output.writeObject(message);
            output.flush();
        } catch (IOException e) {
            System.err.println("Failed to send message to " + username + ": " + e.getMessage());
            close();
        }
    }
    
    public boolean isAuthenticated() {
        return authenticated;
    }
    
    public String getUsername() {
        return username;
    }
    
    public void close() {
        try {
            if (username != null) {
                server.removeAuthenticatedClient(username);
            }
            
            server.removeClient(this);
            
            if (input != null) input.close();
            if (output != null) output.close();
            if (!clientSocket.isClosed()) clientSocket.close();
            
            System.out.println("Client connection closed: " + 
                (username != null ? username : clientSocket.getInetAddress()));
        } catch (IOException e) {
            System.err.println("Error closing client connection: " + e.getMessage());
        }
    }
}
