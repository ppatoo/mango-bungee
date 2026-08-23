/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  com.google.gson.Gson
 */
package dev.flinux.mango.api.handlers;

import com.google.gson.Gson;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;
import dev.flinux.mango.HistoryManager;
import dev.flinux.mango.MangoPlugin;
import dev.flinux.mango.api.MangoApiServer;
import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.logging.Level;

public class HistoryHandler
implements HttpHandler {
    private final MangoPlugin plugin;
    private final Gson gson;

    public HistoryHandler(MangoPlugin plugin, Gson gson) {
        this.plugin = plugin;
        this.gson = gson;
    }

    @Override
    public void handle(HttpExchange exchange) throws IOException {
        if (!"GET".equalsIgnoreCase(exchange.getRequestMethod())) {
            MangoApiServer.sendResponse(exchange, 405, this.gson.toJson(Map.of("error", "Method Not Allowed")));
            return;
        }
        String path = exchange.getRequestURI().getPath();
        String[] parts = path.split("/");
        if (parts.length < 4) {
            MangoApiServer.sendResponse(exchange, 400, this.gson.toJson(Map.of("error", "Missing player name in path (/api/history/PlayerName)")));
            return;
        }
        String playerName = parts[3];
        try {
            List<HistoryManager.HistoryEntry> history = this.plugin.getHistoryManager().getHistory(playerName);
            ArrayList formattedHistory = new ArrayList();
            for (HistoryManager.HistoryEntry entry : history) {
                HashMap<String, Object> entryData = new HashMap<String, Object>();
                entryData.put("brand", entry.getBrand());
                entryData.put("version", entry.getVersion());
                entryData.put("origin", entry.getOrigin());
                entryData.put("date", entry.getLastLogin());
                entryData.put("blocked", entry.isBlocked());
                entryData.put("block_reason", entry.getBlockReason());
                formattedHistory.add(entryData);
            }
            HashMap<String, Object> response = new HashMap<String, Object>();
            response.put("player", playerName);
            response.put("history", formattedHistory);
            MangoApiServer.sendResponse(exchange, 200, this.gson.toJson(response));
        }
        catch (Exception e) {
            this.plugin.getLogger().log(Level.SEVERE, "[Mango API] Failed to fetch history for " + playerName, e);
            MangoApiServer.sendResponse(exchange, 500, this.gson.toJson(Map.of("error", "Internal Server Error")));
        }
    }
}

