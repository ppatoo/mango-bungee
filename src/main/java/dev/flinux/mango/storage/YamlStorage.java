/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  net.md_5.bungee.config.Configuration
 *  net.md_5.bungee.config.ConfigurationProvider
 *  net.md_5.bungee.config.YamlConfiguration
 */
package dev.flinux.mango.storage;

import dev.flinux.mango.HistoryManager;
import dev.flinux.mango.storage.HistoryStorage;
import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.logging.Level;
import java.util.logging.Logger;
import net.md_5.bungee.config.Configuration;
import net.md_5.bungee.config.ConfigurationProvider;
import net.md_5.bungee.config.YamlConfiguration;

public class YamlStorage
implements HistoryStorage {
    private final Logger logger;
    private final File historyDir;
    private final Map<String, List<HistoryManager.HistoryEntry>> history = new ConcurrentHashMap<String, List<HistoryManager.HistoryEntry>>();

    public YamlStorage(Logger logger, File dataFolder) {
        this.logger = logger;
        this.historyDir = new File(dataFolder, "history");
    }

    @Override
    public void init() {
        if (!this.historyDir.exists()) {
            this.historyDir.mkdirs();
        }
        this.migrateOldYamlIfNeeded();
        this.load();
    }

    @Override
    public void close() {
    }

    @Override
    public void saveEntry(String playerName, HistoryManager.HistoryEntry entry) {
        String key = playerName.toLowerCase();
        List entries = this.history.computeIfAbsent(key, k -> Collections.synchronizedList(new ArrayList()));
        entries.add(0, entry);
        this.savePlayer(key);
    }

    @Override
    public void updateEntry(String playerName, HistoryManager.HistoryEntry oldEntry, HistoryManager.HistoryEntry updatedEntry) {
        String key = playerName.toLowerCase();
        List<HistoryManager.HistoryEntry> entries = this.history.get(key);
        if (entries == null) {
            return;
        }
        for (HistoryManager.HistoryEntry entry : entries) {
            if (entry.isBlocked() || !entry.matches(oldEntry.getBrand(), oldEntry.getOrigin())) continue;
            entry.setLastLogin(updatedEntry.getLastLogin());
            entry.setVersion(updatedEntry.getVersion());
            this.savePlayer(key);
            return;
        }
    }

    @Override
    public List<HistoryManager.HistoryEntry> getHistory(String playerName) {
        return this.history.getOrDefault(playerName.toLowerCase(), Collections.emptyList());
    }

    @Override
    public List<HistoryManager.HistoryEntry> getPage(String playerName, int page, int pageSize) {
        int start = (page - 1) * pageSize;
        List<HistoryManager.HistoryEntry> entries = this.getHistory(playerName);
        if (start >= entries.size()) {
            return Collections.emptyList();
        }
        int end = Math.min(start + pageSize, entries.size());
        return entries.subList(start, end);
    }

    @Override
    public int getTotalEntries(String playerName) {
        return this.getHistory(playerName).size();
    }

    @Override
    public int getTotalUniquePlayers() {
        return this.history.size();
    }

    @Override
    public int getTotalBlockedAttempts() {
        int count = 0;
        for (List<HistoryManager.HistoryEntry> entries : this.history.values()) {
            for (HistoryManager.HistoryEntry entry : entries) {
                if (!entry.isBlocked()) continue;
                ++count;
            }
        }
        return count;
    }

    @Override
    public Map<String, Integer> getBrandPopularity() {
        LinkedHashMap<String, Integer> counts = new LinkedHashMap<String, Integer>();
        for (List<HistoryManager.HistoryEntry> entries : this.history.values()) {
            for (HistoryManager.HistoryEntry entry : entries) {
                if (entry.isBlocked() || entry.getBrand() == null) continue;
                counts.merge(entry.getBrand(), 1, Integer::sum);
            }
        }
        return counts;
    }

    @Override
    public Map<String, Integer> getCountryDistribution() {
        LinkedHashMap<String, Integer> counts = new LinkedHashMap<String, Integer>();
        for (List<HistoryManager.HistoryEntry> entries : this.history.values()) {
            for (HistoryManager.HistoryEntry entry : entries) {
                if (entry.isBlocked() || entry.getCountry() == null || entry.getCountry().equals("??")) continue;
                counts.merge(entry.getCountry(), 1, Integer::sum);
            }
        }
        return counts;
    }

    @Override
    public Map<String, List<HistoryManager.HistoryEntry>> searchByBrand(String query) {
        String queryLower = query.toLowerCase();
        LinkedHashMap<String, List<HistoryManager.HistoryEntry>> results = new LinkedHashMap<String, List<HistoryManager.HistoryEntry>>();
        for (Map.Entry<String, List<HistoryManager.HistoryEntry>> playerEntry : this.history.entrySet()) {
            ArrayList<HistoryManager.HistoryEntry> matching = new ArrayList<HistoryManager.HistoryEntry>();
            for (HistoryManager.HistoryEntry entry : playerEntry.getValue()) {
                if (entry.isBlocked() || entry.getBrand() == null || !entry.getBrand().toLowerCase().contains(queryLower)) continue;
                matching.add(entry);
            }
            if (matching.isEmpty()) continue;
            results.put(playerEntry.getKey(), matching);
        }
        return results;
    }

    @Override
    public Map<String, List<HistoryManager.HistoryEntry>> getAllHistory() {
        return Collections.unmodifiableMap(this.history);
    }

    public void bulkInsert(Map<String, List<HistoryManager.HistoryEntry>> allHistory) {
        for (Map.Entry<String, List<HistoryManager.HistoryEntry>> entry : allHistory.entrySet()) {
            List list = Collections.synchronizedList(new ArrayList(entry.getValue()));
            this.history.put(entry.getKey(), list);
            this.savePlayer(entry.getKey());
        }
    }

    public HistoryManager.HistoryEntry findMatchingLogin(String playerName, String brand, String origin) {
        String key = playerName.toLowerCase();
        List<HistoryManager.HistoryEntry> entries = this.history.get(key);
        if (entries == null) {
            return null;
        }
        for (HistoryManager.HistoryEntry entry : entries) {
            if (entry.isBlocked() || !entry.matches(brand, origin)) continue;
            return entry;
        }
        return null;
    }

    private void migrateOldYamlIfNeeded() {
        File oldFile = new File(this.historyDir.getParentFile(), "history.yml");
        if (!oldFile.exists()) {
            return;
        }
        this.logger.info("Found old monolithic history.yml layout. Splitting into individual player files...");
        try {
            Configuration config = ConfigurationProvider.getProvider(YamlConfiguration.class).load(oldFile);
            for (String playerKey : config.getKeys()) {
                List<HistoryManager.HistoryEntry> entries = Collections.synchronizedList(new ArrayList());
                Configuration playerSection = config.getSection(playerKey);
                if (playerSection == null) continue;
                for (String indexStr : playerSection.getKeys()) {
                    Configuration entrySection = playerSection.getSection(indexStr);
                    if (entrySection == null) continue;
                    entries.add(new HistoryManager.HistoryEntry(entrySection.getString("brand", null), entrySection.getString("version", null), entrySection.getString("origin", null), entrySection.getString("last-login", "Unknown"), entrySection.getString("first-join", "Unknown"), entrySection.getString("country", "??"), entrySection.getBoolean("blocked", false), entrySection.getString("block-reason", null)));
                }
                this.history.put(playerKey.toLowerCase(), entries);
                this.savePlayer(playerKey.toLowerCase());
            }
            this.logger.info("Successfully split old history.yml into individual files.");
            File renamed = new File(this.historyDir.getParentFile(), "history.yml.old");
            if (oldFile.renameTo(renamed)) {
                this.logger.info("Renamed history.yml to history.yml.old to prevent re-migration.");
            } else {
                this.logger.warning("Could not rename history.yml! Please manually delete it or the migration will run again.");
            }
        }
        catch (Exception e) {
            this.logger.log(Level.SEVERE, "Failed to migrate old history.yml! The file may be corrupted.", e);
        }
    }

    private void load() {
        File[] files = this.historyDir.listFiles((dir, name) -> name.endsWith(".yml"));
        if (files == null) {
            return;
        }
        for (File file : files) {
            String playerKey = file.getName().substring(0, file.getName().length() - 4);
            try {
                Configuration config = ConfigurationProvider.getProvider(YamlConfiguration.class).load(file);
                List<HistoryManager.HistoryEntry> entries = Collections.synchronizedList(new ArrayList());
                for (String indexStr : config.getKeys()) {
                    Configuration entrySection = config.getSection(indexStr);
                    if (entrySection == null) continue;
                    entries.add(new HistoryManager.HistoryEntry(entrySection.getString("brand", null), entrySection.getString("version", null), entrySection.getString("origin", null), entrySection.getString("last-login", "Unknown"), entrySection.getString("first-join", "Unknown"), entrySection.getString("country", "??"), entrySection.getBoolean("blocked", false), entrySection.getString("block-reason", null)));
                }
                this.history.put(playerKey.toLowerCase(), entries);
            }
            catch (Exception e) {
                this.logger.log(Level.SEVERE, "Failed to load history file for player: " + playerKey, e);
            }
        }
        this.logger.info("Loaded history for " + this.history.size() + " players from individual files.");
    }

    private synchronized void savePlayer(String playerName) {
        try {
            String key = playerName.toLowerCase();
            List<HistoryManager.HistoryEntry> entries = this.history.get(key);
            if (entries == null || entries.isEmpty()) {
                return;
            }
            File playerFile = new File(this.historyDir, key + ".yml");
            Configuration config = new Configuration();
            for (int i = 0; i < entries.size(); ++i) {
                Configuration entrySection = new Configuration();
                HistoryManager.HistoryEntry e = entries.get(i);
                if (e.getBrand() != null) {
                    entrySection.set("brand", (Object)e.getBrand());
                }
                if (e.getVersion() != null) {
                    entrySection.set("version", (Object)e.getVersion());
                }
                if (e.getOrigin() != null) {
                    entrySection.set("origin", (Object)e.getOrigin());
                }
                entrySection.set("last-login", (Object)e.getLastLogin());
                if (e.getFirstJoin() != null) {
                    entrySection.set("first-join", (Object)e.getFirstJoin());
                }
                if (e.getCountry() != null) {
                    entrySection.set("country", (Object)e.getCountry());
                }
                entrySection.set("blocked", (Object)e.isBlocked());
                if (e.getBlockReason() != null) {
                    entrySection.set("block-reason", (Object)e.getBlockReason());
                }
                config.set(String.valueOf(i), (Object)entrySection);
            }
            ConfigurationProvider.getProvider(YamlConfiguration.class).save(config, playerFile);
        }
        catch (IOException e) {
            this.logger.log(Level.SEVERE, "Failed to save history file for player: " + playerName, e);
        }
    }
}

