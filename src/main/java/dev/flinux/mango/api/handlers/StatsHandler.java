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
import dev.flinux.mango.MangoPlugin;
import dev.flinux.mango.api.MangoApiServer;
import java.io.IOException;
import java.util.HashMap;
import java.util.Map;
import java.util.logging.Level;

public class StatsHandler
implements HttpHandler {
    private final MangoPlugin plugin;
    private final Gson gson;

    public StatsHandler(MangoPlugin plugin, Gson gson) {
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
            int totalPlayers = this.plugin.getHistoryManager().getTotalUniquePlayers();
            int totalBlocked = this.plugin.getHistoryManager().getTotalBlockedAttempts();
            Map<String, Integer> brandPopularity = this.plugin.getHistoryManager().getBrandPopularity();
            int javaCount = 0;
            int eaglerCount = 0;
            for (Map.Entry<String, Integer> entry : brandPopularity.entrySet()) {
                String brand = entry.getKey().toLowerCase();
                if (brand.contains("java") || brand.contains("vanilla") || brand.contains("pending")) {
                    javaCount += entry.getValue().intValue();
                    continue;
                }
                eaglerCount += entry.getValue().intValue();
            }
            Map<Object, Object> countries = new HashMap();
            countries = this.plugin.getHistoryManager().getCountryDistribution();
            HashMap<String, Object> response = new HashMap<String, Object>();
            response.put("total_players", totalPlayers);
            response.put("total_blocked", totalBlocked);
            response.put("brand_popularity", brandPopularity);
            response.put("java_count", javaCount);
            response.put("eagler_count", eaglerCount);
            response.put("countries", countries);
            response.put("live_online", this.plugin.getClientTracker().getOnlineCount());
            MangoApiServer.sendResponse(exchange, 200, this.gson.toJson(response));
        }
        catch (Exception e) {
            this.plugin.getLogger().log(Level.SEVERE, "[Mango API] Failed to fetch stats", e);
            MangoApiServer.sendResponse(exchange, 500, this.gson.toJson(Map.of("error", "Internal Server Error")));
        }
    }
}

