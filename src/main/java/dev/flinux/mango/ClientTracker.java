/*
 * Decompiled with CFR 0.152.
 */
package dev.flinux.mango;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public class ClientTracker {
    private final Map<String, PlayerInfo> playerData = new ConcurrentHashMap<String, PlayerInfo>();

    public void track(String playerName, String uuid, String brand, String version, String origin) {
        this.playerData.put(playerName.toLowerCase(), new PlayerInfo(playerName, uuid, brand, version, origin));
    }

    public void untrack(String playerName) {
        this.playerData.remove(playerName.toLowerCase());
    }

    public void updateBrand(String playerName, String brand) {
        PlayerInfo info = this.getPlayerInfo(playerName);
        if (info != null) {
            info.setBrand(brand);
        }
    }

    public PlayerInfo getPlayerInfo(String playerName) {
        return this.playerData.get(playerName.toLowerCase());
    }

    public Map<String, List<String>> getPlayersByBrand() {
        LinkedHashMap<String, List<String>> grouped = new LinkedHashMap<String, List<String>>();
        for (PlayerInfo info : this.playerData.values()) {
            grouped.computeIfAbsent(info.getBrand(), k -> new ArrayList()).add(info.getUsername());
        }
        return grouped;
    }

    public int getOnlineCount() {
        return this.playerData.size();
    }

    public List<PlayerInfo> searchByBrand(String query) {
        String queryLower = query.toLowerCase();
        ArrayList<PlayerInfo> results = new ArrayList<PlayerInfo>();
        for (PlayerInfo info : this.playerData.values()) {
            if (!info.getBrand().toLowerCase().contains(queryLower)) continue;
            results.add(info);
        }
        return results;
    }

    public static class PlayerInfo {
        private final String username;
        private final String uuid;
        private String brand;
        private final String version;
        private final String origin;

        public PlayerInfo(String username, String uuid, String brand, String version, String origin) {
            this.username = username;
            this.uuid = uuid;
            this.brand = brand != null ? brand : "Unknown";
            this.version = version;
            this.origin = origin;
        }

        public String getUsername() {
            return this.username;
        }

        public String getUuid() {
            return this.uuid;
        }

        public String getBrand() {
            return this.brand;
        }

        public void setBrand(String brand) {
            this.brand = brand;
        }

        public String getVersion() {
            return this.version;
        }

        public String getOrigin() {
            return this.origin;
        }
    }
}

