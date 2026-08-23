/*
 * Decompiled with CFR 0.152.
 */
package dev.flinux.mango.storage;

import dev.flinux.mango.HistoryManager;
import java.util.List;
import java.util.Map;

public interface HistoryStorage {
    public void init();

    public void close();

    public void saveEntry(String var1, HistoryManager.HistoryEntry var2);

    public void updateEntry(String var1, HistoryManager.HistoryEntry var2, HistoryManager.HistoryEntry var3);

    public List<HistoryManager.HistoryEntry> getHistory(String var1);

    public List<HistoryManager.HistoryEntry> getPage(String var1, int var2, int var3);

    public int getTotalEntries(String var1);

    public int getTotalUniquePlayers();

    public int getTotalBlockedAttempts();

    public Map<String, Integer> getBrandPopularity();

    public Map<String, Integer> getCountryDistribution();

    public Map<String, List<HistoryManager.HistoryEntry>> searchByBrand(String var1);

    public Map<String, List<HistoryManager.HistoryEntry>> getAllHistory();
}

