/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.restaurant.ordersystem.server;

import java.io.IOException;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

public class OrderServer {
    public static final int PORT = 5000;

    // Thread-safe list of connected screens: Swing apps and browsers together
    private final List<ClientHandler> clients = new CopyOnWriteArrayList<>();
    private final RestaurantService service;

    public OrderServer(RestaurantService service) {
        this.service = service;
    }

    public void start() throws IOException {
        try (ServerSocket serverSocket = new ServerSocket(PORT)) {
            System.out.println("Server started on port " + PORT);
            while (true) {
                Socket socket = serverSocket.accept();        // waits for a screen to connect
                SocketConnection connection;
                try {
                    connection = new SocketConnection(socket);
                } catch (IOException e) {
                    try { socket.close(); } catch (IOException ignored) { }   // bad connection: skip it, keep serving others
                    continue;
                }
                ClientHandler handler = new ClientHandler(connection, this, service);
                addClient(handler);
                new Thread(() -> connection.readLoop(handler)).start();   // one thread per client
            }
        }
    }

    public void addClient(ClientHandler c) {
        clients.add(c);
        System.out.println("Client connected. Total: " + clients.size());
    }

    // Announce something to every connected screen
    public void broadcast(String message) {
        for (ClientHandler c : clients) c.send(message);
    }
    
        // Logs out every screen where this staff member is logged in (used when their account is deleted)
    public void kickStaff(int staffId) {
        for (ClientHandler c : clients) {
            if (c.getStaffId() == staffId) c.forceLogout();
        }
    }
    
    public void removeClient(ClientHandler c) {
        clients.remove(c);
        System.out.println("Client disconnected. Total: " + clients.size());
    }

    public static void main(String[] args) {
        WebServer web = null;
        try {
            RestaurantService service = new RestaurantService();
            OrderServer server = new OrderServer(service);
            // Web UI on port 8080; if it can't start, the Swing apps still work
            try {
                web = new WebServer(server, service);
                web.start();
                System.out.println("Web UI: http://" + WebServer.lanAddress() + ":" + WebServer.PORT
                                   + "  (on this computer: http://localhost:" + WebServer.PORT + ")");
            } catch (Exception | LinkageError e) {   // LinkageError: Javalin jars missing from the classpath
                web = null;
                System.out.println("Web UI failed to start (is port " + WebServer.PORT + " in use?): " + e);
            }
            server.start();
        } catch (Exception e) {
            System.out.println("Server failed: " + e.getMessage());
            if (web != null) web.stop();   // don't leave the web half running without the socket server
        }
    }
}
