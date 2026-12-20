/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.restaurant.ordersystem.client;

import java.io.*;
import java.net.Socket;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import javax.swing.SwingUtilities;

public class ServerConnection {
    public static final String HOST = "localhost";
    public static final int PORT = 5000;

    private static ServerConnection instance;

    private Socket socket;
    private PrintWriter out;
    private volatile boolean connected = false;
    private final List<MessageListener> listeners = new CopyOnWriteArrayList<>();

    private ServerConnection() { }

    // Singleton: each app has one connection to the server
    public static synchronized ServerConnection getInstance() {
        if (instance == null) instance = new ServerConnection();
        return instance;
    }

    public void connect() throws IOException {
        socket = new Socket(HOST, PORT);
        out = new PrintWriter(socket.getOutputStream(), true);
        BufferedReader in = new BufferedReader(new InputStreamReader(socket.getInputStream()));
        connected = true;

        // Background thread listens for server messages
        Thread reader = new Thread(() -> {
            try {
                String line;
                while ((line = in.readLine()) != null) {
                    final String msg = line;
                    // Swing rule: screens may only be updated on the Swing thread
                    SwingUtilities.invokeLater(() -> notifyListeners(msg));
                }
            } catch (IOException e) {
                // connection dropped
            }
            connected = false;
            SwingUtilities.invokeLater(() -> notifyListeners("DISCONNECTED"));
        });
        reader.setDaemon(true); // stops automatically when the app closes
        reader.start();
    }

    // Each screen handles the message on its own; one crashing can't stop the rest
    private void notifyListeners(String msg) {
        for (MessageListener l : listeners) {
            try {
                l.onMessage(msg);
            } catch (Exception e) {
                System.out.println("Screen failed to handle '" + msg + "': " + e);
            }
        }
    }

    public synchronized void send(String message) {
        // Offline: tell the screen again, instead of silently dropping what the user just did
        if (!connected) {
            SwingUtilities.invokeLater(() -> notifyListeners("DISCONNECTED"));
            return;
        }
        out.println(message);
    }

    public void addListener(MessageListener l) { listeners.add(l); }
    public void removeListener(MessageListener l) { listeners.remove(l); }
}
