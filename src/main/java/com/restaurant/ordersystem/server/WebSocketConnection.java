package com.restaurant.ordersystem.server;

import io.javalin.websocket.WsContext;

// A browser connected to /ws. Each WebSocket text message is one protocol line.
public class WebSocketConnection implements ClientConnection {
    private final WsContext ctx;

    public WebSocketConnection(WsContext ctx) {
        this.ctx = ctx;
    }

    // Broadcasts come from many threads at once: one send at a time per browser keeps messages in order
    @Override
    public synchronized void send(String message) {
        try {
            if (ctx.session.isOpen()) ctx.send(message);
        } catch (Exception e) {
            // browser already gone: WebServer's onClose/onError does the cleanup
        }
    }

    @Override
    public void close() {
        try { ctx.closeSession(); } catch (Exception ignored) { }
    }
}
