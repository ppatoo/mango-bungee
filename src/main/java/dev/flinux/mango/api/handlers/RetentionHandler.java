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
import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.logging.Level;

public class RetentionHandler
implements HttpHandler {
    private final MangoPlugin plugin;
    private final Gson gson;
    private static final SimpleDateFormat DATE_FORMAT = new SimpleDateFormat("MM/dd/yy hh:mm a");

    public RetentionHandler(MangoPlugin plugin, Gson gson) {
        this.plugin = plugin;
        this.gson = gson;
    }

    @Override
    public void handle(HttpExchange exchange) throws IOException {
        if (!"GET".equalsIgnoreCase(exchange.getRequestMethod())) {
            MangoApiServer.sendResponse(exchange, 405, this.gson.toJson(Map.of("error", "Method Not Allowed")));
            return;
        }
        try {
            Map<String, List<HistoryManager.HistoryEntry>> allHistory = this.plugin.getHistoryManager().getStorage().getAllHistory();
            long now = System.currentTimeMillis();
            long dayMs = 86400000L;
            long weekMs = 7L * dayMs;
            int dau = 0;
            int wau = 0;
            int newPlayers = 0;
            int returningPlayers = 0;
            int churnedCount = 0;
            for (Map.Entry<String, List<HistoryManager.HistoryEntry>> playerEntry : allHistory.entrySet()) {
                List<HistoryManager.HistoryEntry> entries = playerEntry.getValue();
                if (entries.isEmpty()) continue;
                HistoryManager.HistoryEntry firstEntry = entries.get(entries.size() - 1);
                HistoryManager.HistoryEntry lastEntry = entries.get(0);
                long firstJoinTime = this.parseDate(firstEntry.getFirstJoin());
                long lastJoinTime = this.parseDate(lastEntry.getLastLogin());
                if (now - lastJoinTime <= dayMs) {
                    ++dau;
                }
                if (now - lastJoinTime <= weekMs) {
                    ++wau;
                }
                if (now - firstJoinTime <= weekMs) {
                    ++newPlayers;
                } else {
                    ++returningPlayers;
                }
                if (now - lastJoinTime <= 14L * dayMs) continue;
                ++churnedCount;
            }
            HashMap<String, Integer> response = new HashMap<String, Integer>();
            response.put("dau", dau);
            response.put("wau", wau);
            response.put("new_players", newPlayers);
            response.put("returning_players", returningPlayers);
            response.put("churned_count", churnedCount);
            response.put("total_unique", allHistory.size());
            MangoApiServer.sendResponse(exchange, 200, this.gson.toJson(response));
        }
        catch (Exception e) {
            this.plugin.getLogger().log(Level.SEVERE, "[Mango API] Failed to fetch retention stats", e);
            MangoApiServer.sendResponse(exchange, 500, this.gson.toJson(Map.of("error", "Internal Server Error")));
        }
    }

    private long parseDate(String dateStr) {
        if (dateStr == null || dateStr.equals("Unknown")) {
            return 0L;
        }
        try {
            return DATE_FORMAT.parse(dateStr).getTime();
        }
        catch (ParseException e) {
            return 0L;
        }
    }
}

