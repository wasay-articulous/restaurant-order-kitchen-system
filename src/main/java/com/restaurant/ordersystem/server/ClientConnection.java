package com.restaurant.ordersystem.server;

// One connected screen, whatever it uses to reach the server: a plain socket (Swing apps)
// or a WebSocket (web UI). ClientHandler only talks to this, so both kinds share all the logic.
public interface ClientConnection {
    void send(String message);   // one protocol line, e.g. "COURSE_UPDATE|12|3|READY|MAIN|Beef Burger x1"
    void close();
}
