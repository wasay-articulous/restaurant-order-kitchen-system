package com.restaurant.ordersystem.server;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.net.Socket;

// A Swing app connected over a plain TCP socket (port 5000)
public class SocketConnection implements ClientConnection {
    private final Socket socket;
    private final PrintWriter out;

    public SocketConnection(Socket socket) throws IOException {
        this.socket = socket;
        // Ready to send before this client is added to the broadcast list
        this.out = new PrintWriter(socket.getOutputStream(), true);
    }

    // Locked so two threads can't write to this screen at the same time
    @Override
    public synchronized void send(String message) {
        out.println(message);
    }

    @Override
    public void close() {
        try { socket.close(); } catch (IOException ignored) { }
    }

    // Runs on this screen's own thread: hands every line to the handler until the screen disconnects
    public void readLoop(ClientHandler handler) {
        try (BufferedReader in = new BufferedReader(new InputStreamReader(socket.getInputStream()))) {
            String line;
            while ((line = in.readLine()) != null) {   // waits (sleeps) until a message arrives
                handler.handle(line);
            }
        } catch (IOException e) {
            // screen closed or connection dropped
        } finally {
            handler.disconnected();
        }
    }
}
