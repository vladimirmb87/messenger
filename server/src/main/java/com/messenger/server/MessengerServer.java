package com.messenger.server;

import com.messenger.server.handler.ClientHandler;
import com.messenger.shared.Message;
import java.io.IOException;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class MessengerServer {
    private static final int PORT = 8080;
    private static final int MAX_CLIENTS = 100;
    
    private final ServerSocket serverSocket;
    private final ExecutorService executorService;
    private final CopyOnWriteArrayList<ClientHandler> clients;
    private final ConcurrentHashMap<String, ClientHandler> authenticatedClients;
    
    public MessengerServer() throws IOException {
        this.serverSocket = new ServerSocket(PORT);
        this.executorService = Executors.newFixedThreadPool(MAX_CLIENTS);
        this.clients = new CopyOnWriteArrayList<>();
        this.authenticatedClients = new ConcurrentHashMap<>();
    }
    
    public void start() {
        System.out.println("Messenger Server started on port " + PORT);
        System.out.println("Waiting for clients...");
        
        try {
            while (!serverSocket.isClosed()) {
                Socket clientSocket = serverSocket.accept();
                System.out.println("New client connected: " + clientSocket.getInetAddress());
                
                ClientHandler clientHandler = new ClientHandler(clientSocket, this);
                clients.add(clientHandler);
                executorService.submit(clientHandler);
            }
        } catch (IOException e) {
            if (!serverSocket.isClosed()) {
                System.err.println("Server error: " + e.getMessage());
            }
        } finally {
            shutdown();
        }
    }
    
    public void broadcastMessage(Message message, ClientHandler sender) {
        for (ClientHandler client : clients) {
            if (client != sender && client.isAuthenticated()) {
                client.sendMessage(message);
            }
        }
    }
    
    public void sendPrivateMessage(Message message) {
        ClientHandler receiver = authenticatedClients.get(message.receiver());
        if (receiver != null) {
            receiver.sendMessage(message);
        }
    }
    
    public void addAuthenticatedClient(String username, ClientHandler clientHandler) {
        authenticatedClients.put(username, clientHandler);
        

        String onlineUsers = String.join(",", authenticatedClients.keySet());
        Message userListMessage = Message.createUserList(onlineUsers);
        clientHandler.sendMessage(userListMessage);

        broadcastOnlineUsers();
        
        System.out.println("User authenticated: " + username);
    }
    
    public void removeAuthenticatedClient(String username) {
        authenticatedClients.remove(username);
        broadcastOnlineUsers();
        System.out.println("User disconnected: " + username);
    }
    
    public void removeClient(ClientHandler clientHandler) {
        clients.remove(clientHandler);
        String username = clientHandler.getUsername();
        if (username != null) {
            removeAuthenticatedClient(username);
            broadcastMessage(Message.createDisconnect(username), clientHandler);
        }
    }
    
    private void broadcastOnlineUsers() {
        String onlineUsers = String.join(",", authenticatedClients.keySet());
        Message userListMessage = Message.createUserList(onlineUsers);

        for (ClientHandler client : clients) {
            if (client.isAuthenticated()) {
                client.sendMessage(userListMessage);
            }
        }
    }
    
    public void shutdown() {
        try {
            System.out.println("Shutting down server...");
            
            for (ClientHandler client : clients) {
                client.close();
            }
            
            executorService.shutdown();
            
            if (!serverSocket.isClosed()) {
                serverSocket.close();
            }
            
            System.out.println("Server shut down successfully");
        } catch (IOException e) {
            System.err.println("Error during shutdown: " + e.getMessage());
        }
    }
    
    public static void main(String[] args) {
        try {
            MessengerServer server = new MessengerServer();
            
            Runtime.getRuntime().addShutdownHook(new Thread(server::shutdown));
            
            server.start();
        } catch (IOException e) {
            System.err.println("Failed to start server: " + e.getMessage());
            System.exit(1);
        }
    }
}
