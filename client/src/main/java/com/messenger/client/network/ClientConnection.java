package com.messenger.client.network;

import com.messenger.shared.Message;
import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.net.Socket;
import java.util.function.Consumer;

public class ClientConnection {
    private static final String SERVER_HOST = "localhost";
    private static final int SERVER_PORT = 8080;
    
    private Socket socket;
    private ObjectOutputStream output;
    private ObjectInputStream input;
    private Consumer<Message> messageHandler;
    private volatile boolean connected = false;
    
    public void setMessageHandler(Consumer<Message> messageHandler) {
        this.messageHandler = messageHandler;
    }
    
    public boolean connect() {
        try {
            socket = new Socket(SERVER_HOST, SERVER_PORT);
            output = new ObjectOutputStream(socket.getOutputStream());
            input = new ObjectInputStream(socket.getInputStream());
            connected = true;
            
            startMessageListener();
            return true;
        } catch (IOException e) {
            System.err.println("Failed to connect to server: " + e.getMessage());
            return false;
        }
    }
    
    private void startMessageListener() {
        Thread listenerThread = new Thread(() -> {
            while (connected && !socket.isClosed()) {
                try {
                    Message message = (Message) input.readObject();
                    if (messageHandler != null) {
                        messageHandler.accept(message);
                    }
                } catch (IOException e) {
                    if (connected) {
                        System.err.println("Connection lost: " + e.getMessage());
                        connected = false;
                    }
                    break;
                } catch (ClassNotFoundException e) {
                    System.err.println("Invalid message format: " + e.getMessage());
                }
            }
        });
        
        listenerThread.setDaemon(true);
        listenerThread.start();
    }
    
    public void sendMessage(Message message) {
        if (!connected || output == null) {
            System.err.println("Not connected to server");
            return;
        }
        
        try {
            output.writeObject(message);
            output.flush();
        } catch (IOException e) {
            System.err.println("Failed to send message: " + e.getMessage());
            connected = false;
        }
    }
    
    public boolean isConnected() {
        return connected && socket != null && !socket.isClosed();
    }
    
    public void disconnect() {
        connected = false;
        
        try {
            if (input != null) input.close();
            if (output != null) output.close();
            if (socket != null && !socket.isClosed()) socket.close();
        } catch (IOException e) {
            System.err.println("Error during disconnect: " + e.getMessage());
        }
    }
}
