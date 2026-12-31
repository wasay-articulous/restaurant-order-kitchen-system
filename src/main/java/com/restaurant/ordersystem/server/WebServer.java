package com.restaurant.ordersystem.server;

import io.javalin.Javalin;
import io.javalin.http.staticfiles.Location;
import java.net.DatagramSocket;
import java.net.Inet4Address;
import java.net.InetAddress;
import java.net.NetworkInterface;
import java.time.Duration;
import java.util.Collections;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;

// HTTP server for the web UI (port 8080), in the same process as the socket server:
// serves the pages in src/main/resources/public and a WebSocket at /ws that speaks the same protocol
public class WebServer {
    public static final int PORT = 8080;

    private final OrderServer server;
    private final RestaurantService service;
    private final Map<String, ClientHandler> browsers = new ConcurrentHashMap<>();   // WebSocket session id -> handler
    private Javalin app;

    public WebServer(OrderServer server, RestaurantService service) {
        this.server = server;
        this.service = service;
    }

    public void start() {
        app = Javalin.create(config -> {
            config.startup.showJavalinBanner = false;
            config.staticFiles.add("/public", Location.CLASSPATH);
            // Browsers are pinged every 15 s; one that stops answering for 60 s counts as disconnected
            config.jetty.modifyWebSocketServletFactory(factory -> factory.setIdleTimeout(Duration.ofSeconds(60)));

            config.routes.ws("/ws", ws -> {
                ws.onConnect(ctx -> {
                    ctx.enableAutomaticPings(15, TimeUnit.SECONDS);
                    ClientHandler handler = new ClientHandler(new WebSocketConnection(ctx), server, service);
                    browsers.put(ctx.sessionId(), handler);
                    server.addClient(handler);   // same broadcast list as the Swing apps
                });
                // Jetty delivers one session's messages one after another, like a socket's read loop
                ws.onMessage(ctx -> {
                    ClientHandler handler = browsers.get(ctx.sessionId());
                    if (handler != null) handler.handle(ctx.message());
                });
                ws.onClose(ctx -> disconnect(ctx.sessionId()));
                ws.onError(ctx -> disconnect(ctx.sessionId()));
            });
        });
        app.start(PORT);
    }

    public void stop() {
        if (app != null) app.stop();
    }

    // Same cleanup as a socket disconnect; runs only once even if both onError and onClose fire
    private void disconnect(String sessionId) {
        ClientHandler handler = browsers.remove(sessionId);
        if (handler != null) handler.disconnected();
    }

    // Best guess at this computer's address on the WiFi/LAN, for opening the web UI from other devices
    public static String lanAddress() {
        // The address used to reach the internet; connect() on UDP only picks a route, it sends nothing
        try (DatagramSocket s = new DatagramSocket()) {
            s.connect(InetAddress.getByName("8.8.8.8"), 53);
            InetAddress a = s.getLocalAddress();
            if (a instanceof Inet4Address && !a.isAnyLocalAddress() && !a.isLoopbackAddress()) return a.getHostAddress();
        } catch (Exception ignored) { }
        // No internet route (e.g. a hotspot without data): first private IPv4 address of a real adapter
        try {
            for (NetworkInterface ni : Collections.list(NetworkInterface.getNetworkInterfaces())) {
                if (!ni.isUp() || ni.isLoopback() || ni.isVirtual()) continue;
                for (InetAddress a : Collections.list(ni.getInetAddresses())) {
                    if (a instanceof Inet4Address && a.isSiteLocalAddress()) return a.getHostAddress();
                }
            }
        } catch (Exception ignored) { }
        return "localhost";
    }
}
