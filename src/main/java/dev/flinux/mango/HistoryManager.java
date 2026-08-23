/*
 * Decompiled with CFR 0.152.
 */
package dev.flinux.mango;

import dev.flinux.mango.storage.HistoryStorage;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Map;
import java.util.Objects;

public class HistoryManager {
    private static final int ENTRIES_PER_PAGE = 5;
    private static final SimpleDateFormat DATE_FORMAT = new SimpleDateFormat("MM/dd/yy hh:mm a");
    private final HistoryStorage storage;

    public HistoryManager(HistoryStorage storage) {
        this.storage = storage;
    }

    public HistoryStorage getStorage() {
        return this.storage;
    }

    public void init() {
        this.storage.init();
    }

    public void close() {
        this.storage.close();
    }

    public void recordLogin(String playerName, String brand, String version, String origin, String country) {
        String now = DATE_FORMAT.format(new Date());
        this.storage.saveEntry(playerName, new HistoryEntry(brand, version, origin, now, now, country, false, null));
    }

    public void recordBlock(String playerName, String brand, String version, String origin, String country, String reason) {
        String now = DATE_FORMAT.format(new Date());
        this.storage.saveEntry(playerName, new HistoryEntry(brand, version, origin, now, now, country, true, reason));
    }

    public Map<String, Integer> getCountryDistribution() {
        return this.storage.getCountryDistribution();
    }

    public List<HistoryEntry> getHistory(String playerName) {
        return this.storage.getHistory(playerName);
    }

    public List<HistoryEntry> getPage(String playerName, int page) {
        return this.storage.getPage(playerName, page, 5);
    }

    public int getTotalPages(String playerName) {
        int size = this.storage.getTotalEntries(playerName);
        return Math.max(1, (int)Math.ceil((double)size / 5.0));
    }

    public int getTotalUniquePlayers() {
        return this.storage.getTotalUniquePlayers();
    }

    public Map<String, Integer> getBrandPopularity() {
        return this.storage.getBrandPopularity();
    }

    public int getTotalBlockedAttempts() {
        return this.storage.getTotalBlockedAttempts();
    }

    public Map<String, List<HistoryEntry>> searchHistoryByBrand(String query) {
        return this.storage.searchByBrand(query);
    }

    public static class HistoryEntry {
        private String brand;
        private String version;
        private String origin;
        private String lastLogin;
        private String firstJoin;
        private String country;
        private final boolean blocked;
        private final String blockReason;

        public HistoryEntry(String brand, String version, String origin, String lastLogin, String firstJoin, String country, boolean blocked, String blockReason) {
            this.brand = brand;
            this.version = version;
            this.origin = origin;
            this.lastLogin = lastLogin;
            this.firstJoin = firstJoin;
            this.country = country;
            this.blocked = blocked;
            this.blockReason = blockReason;
        }

        public String getBrand() {
            return this.brand;
        }

        public String getVersion() {
            return this.version;
        }

        public String getOrigin() {
            return this.origin;
        }

        public String getLastLogin() {
            return this.lastLogin;
        }

        public String getFirstJoin() {
            return this.firstJoin;
        }

        public String getCountry() {
            return this.country;
        }

        public boolean isBlocked() {
            return this.blocked;
        }

        public String getBlockReason() {
            return this.blockReason;
        }

        public void setLastLogin(String lastLogin) {
            this.lastLogin = lastLogin;
        }

        public void setVersion(String version) {
            this.version = version;
        }

        public void setCountry(String country) {
            this.country = country;
        }

        public boolean matches(String otherBrand, String otherOrigin) {
            return Objects.equals(HistoryEntry.normalize(this.brand), HistoryEntry.normalize(otherBrand)) && Objects.equals(HistoryEntry.normalize(this.origin), HistoryEntry.normalize(otherOrigin));
        }

        private static String normalize(String s) {
            return s == null ? null : s.toLowerCase();
        }
    }
}

