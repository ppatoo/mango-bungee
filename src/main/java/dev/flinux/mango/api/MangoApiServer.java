/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  com.google.gson.Gson
 */
package dev.flinux.mango.api;

import com.google.gson.Gson;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;
import com.sun.net.httpserver.HttpServer;
import dev.flinux.mango.MangoPlugin;
import dev.flinux.mango.api.handlers.HistoryHandler;
import dev.flinux.mango.api.handlers.RetentionHandler;
import dev.flinux.mango.api.handlers.StatsHandler;
import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.concurrent.Executors;
import java.util.logging.Level;

public class MangoApiServer {
    private final MangoPlugin plugin;
    private final Gson gson;
    private HttpServer server;

    public MangoApiServer(MangoPlugin plugin) {
        this.plugin = plugin;
        this.gson = new Gson();
    }

    public void start() {
        if (!this.plugin.getMangoConfig().isApiEnabled()) {
            return;
        }
        int port = this.plugin.getMangoConfig().getApiPort();
        try {
            this.server = HttpServer.create(new InetSocketAddress(port), 0);
            this.server.createContext("/api/stats", new AuthWrapper(new StatsHandler(this.plugin, this.gson)));
            this.server.createContext("/api/history/", new AuthWrapper(new HistoryHandler(this.plugin, this.gson)));
            this.server.createContext("/api/retention", new AuthWrapper(new RetentionHandler(this.plugin, this.gson)));
            this.server.setExecutor(Executors.newCachedThreadPool());
            this.server.start();
            this.plugin.getLogger().info("[Mango] REST API started on port " + port);
        }
        catch (IOException e) {
            this.plugin.getLogger().log(Level.SEVERE, "[Mango] Failed to start REST API on port " + port, e);
        }
    }

    public void stop() {
        if (this.server != null) {
            this.server.stop(0);
            this.plugin.getLogger().info("[Mango] REST API stopped.");
        }
    }

    public static void sendResponse(HttpExchange exchange, int statusCode, String jsonResponse) throws IOException {
        byte[] responseBytes = jsonResponse.getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().set("Content-Type", "application/json");
        exchange.sendResponseHeaders(statusCode, responseBytes.length);
        try (OutputStream os = exchange.getResponseBody();){
            os.write(responseBytes);
        }
    }

    public void sendError(HttpExchange exchange, int statusCode, String message) throws IOException {
        HashMap<String, String> error = new HashMap<String, String>();
        error.put("error", message);
        MangoApiServer.sendResponse(exchange, statusCode, this.gson.toJson(error));
    }

    private class AuthWrapper
    implements HttpHandler {
        private final HttpHandler defaultHandler;

        public AuthWrapper(HttpHandler defaultHandler) {
            this.defaultHandler = defaultHandler;
        }

        @Override
        public void handle(HttpExchange exchange) throws IOException {
            String expectedToken = MangoApiServer.this.plugin.getMangoConfig().getApiToken();
            String authHeader = exchange.getRequestHeaders().getFirst("Authorization");
            if (authHeader == null || !authHeader.equals("Bearer " + expectedToken)) {
                MangoApiServer.this.sendError(exchange, 401, "Unauthorized: Invalid or missing Bearer token");
                return;
            }
            this.defaultHandler.handle(exchange);
        }
    }
}

