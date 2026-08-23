/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  dev.flinux.mango.bstats.bungeecord.Metrics
 *  dev.flinux.mango.bstats.charts.CustomChart
 *  dev.flinux.mango.bstats.charts.SimplePie
 *  net.md_5.bungee.api.ChatColor
 *  net.md_5.bungee.api.CommandSender
 *  net.md_5.bungee.api.chat.BaseComponent
 *  net.md_5.bungee.api.chat.TextComponent
 *  net.md_5.bungee.api.plugin.Command
 *  net.md_5.bungee.api.plugin.Listener
 *  net.md_5.bungee.api.plugin.Plugin
 */
package dev.flinux.mango;

import dev.flinux.mango.AntiVPN;
import dev.flinux.mango.ClientTracker;
import dev.flinux.mango.HistoryManager;
import dev.flinux.mango.MangoConfig;
import dev.flinux.mango.api.MangoApiServer;
import dev.flinux.mango.bstats.bungeecord.Metrics;
import dev.flinux.mango.bstats.charts.CustomChart;
import dev.flinux.mango.bstats.charts.SimplePie;
import dev.flinux.mango.commands.MangoCommand;
import dev.flinux.mango.listeners.LoginListener;
import dev.flinux.mango.listeners.NLoginListener;
import dev.flinux.mango.listeners.TabCompleteListener;
import dev.flinux.mango.storage.HistoryStorage;
import dev.flinux.mango.storage.SqlStorage;
import dev.flinux.mango.storage.YamlStorage;
import java.io.File;
import java.util.List;
import java.util.Map;
import java.util.logging.Level;
import net.md_5.bungee.api.ChatColor;
import net.md_5.bungee.api.CommandSender;
import net.md_5.bungee.api.chat.BaseComponent;
import net.md_5.bungee.api.chat.TextComponent;
import net.md_5.bungee.api.plugin.Command;
import net.md_5.bungee.api.plugin.Listener;
import net.md_5.bungee.api.plugin.Plugin;

public class MangoPlugin
extends Plugin {
    private MangoConfig mangoConfig;
    private ClientTracker clientTracker;
    private HistoryManager historyManager;
    private HistoryStorage historyStorage;
    private AntiVPN antiVPN;
    private MangoApiServer apiServer;

    public void onEnable() {
        this.mangoConfig = new MangoConfig(this);
        this.mangoConfig.load();
        this.clientTracker = new ClientTracker();
        this.historyStorage = this.createStorage();
        this.historyStorage.init();
        this.migrateYamlIfNeeded();
        this.historyManager = new HistoryManager(this.historyStorage);
        this.antiVPN = new AntiVPN(this);
        this.getProxy().getPluginManager().registerListener((Plugin)this, (Listener)new LoginListener(this));
        this.getProxy().getPluginManager().registerListener((Plugin)this, (Listener)new TabCompleteListener(this));
        if (this.getProxy().getPluginManager().getPlugin("nLogin") != null) {
            this.getProxy().getPluginManager().registerListener((Plugin)this, (Listener)new NLoginListener(this));
        }
        this.getProxy().getPluginManager().registerCommand((Plugin)this, (Command)new MangoCommand(this));
        this.apiServer = new MangoApiServer(this);
        this.apiServer.start();
        Metrics metrics = new Metrics((Plugin)this, 31017);
        metrics.addCustomChart((CustomChart)new SimplePie("client_types", () -> {
            int online = this.clientTracker.getOnlineCount();
            if (online == 0) {
                return "No Players";
            }
            long eaglerCount = this.clientTracker.getPlayersByBrand().entrySet().stream().filter(e -> !((String)e.getKey()).equalsIgnoreCase("Java") && !((String)e.getKey()).equalsIgnoreCase("Java (Pending)")).mapToLong(e -> ((List)e.getValue()).size()).sum();
            double percent = (double)eaglerCount / (double)online;
            return percent > 0.5 ? "Mostly Eaglercraft" : "Mostly Java";
        }));
        this.printBanner();
        CommandSender console = this.getProxy().getConsole();
        console.sendMessage((BaseComponent)new TextComponent(String.valueOf(ChatColor.GRAY) + String.valueOf(this.getDescription())));
        console.sendMessage((BaseComponent)new TextComponent(""));
        console.sendMessage((BaseComponent)new TextComponent(String.valueOf(ChatColor.GRAY) + "  Storage: " + String.valueOf(ChatColor.WHITE) + this.mangoConfig.getStorageType()));
        console.sendMessage((BaseComponent)new TextComponent(String.valueOf(ChatColor.GRAY) + "  Blocked words: " + String.valueOf(ChatColor.WHITE) + this.mangoConfig.getBlockedWords().size()));
        console.sendMessage((BaseComponent)new TextComponent(String.valueOf(ChatColor.GRAY) + "  Blocked brands: " + String.valueOf(ChatColor.WHITE) + this.mangoConfig.getBlockedBrands().size()));
        console.sendMessage((BaseComponent)new TextComponent(String.valueOf(ChatColor.GRAY) + "  Blocked versions: " + String.valueOf(ChatColor.WHITE) + this.mangoConfig.getBlockedVersions().size()));
        console.sendMessage((BaseComponent)new TextComponent(String.valueOf(ChatColor.GRAY) + "  Blocked origins: " + String.valueOf(ChatColor.WHITE) + this.mangoConfig.getBlockedOrigins().size()));
        console.sendMessage((BaseComponent)new TextComponent(""));
        console.sendMessage((BaseComponent)new TextComponent(String.valueOf(ChatColor.GREEN) + "  Mango is now Enabled!"));
        console.sendMessage((BaseComponent)new TextComponent(""));
    }

    public void onDisable() {
        if (this.apiServer != null) {
            this.apiServer.stop();
        }
        if (this.historyStorage != null) {
            this.historyStorage.close();
        }
        this.printBanner();
        CommandSender console = this.getProxy().getConsole();
        console.sendMessage((BaseComponent)new TextComponent(String.valueOf(ChatColor.RED) + "  Mango has been disabled"));
        console.sendMessage((BaseComponent)new TextComponent(""));
    }

    private HistoryStorage createStorage() {
        String type;
        switch (type = this.mangoConfig.getStorageType()) {
            case "mysql": {
                this.getLogger().info("Using MySQL storage.");
                return new SqlStorage(this.getLogger(), this.mangoConfig.getMysqlHost(), this.mangoConfig.getMysqlPort(), this.mangoConfig.getMysqlDatabase(), this.mangoConfig.getMysqlUsername(), this.mangoConfig.getMysqlPassword(), this.mangoConfig.getMysqlTablePrefix());
            }
            case "yaml": {
                this.getLogger().info("Using YAML storage.");
                return new YamlStorage(this.getLogger(), this.getDataFolder());
            }
        }
        this.getLogger().info("Using SQLite storage.");
        return new SqlStorage(this.getLogger(), new File(this.getDataFolder(), "history.db").getAbsolutePath());
    }

    private void migrateYamlIfNeeded() {
        HistoryStorage historyStorage = this.historyStorage;
        if (historyStorage instanceof SqlStorage) {
            SqlStorage sqlStorage = (SqlStorage)historyStorage;
            File yamlFile = new File(this.getDataFolder(), "history.yml");
            if (yamlFile.exists()) {
                this.getLogger().info("Found history.yml \u2014 migrating data to SQL storage...");
                YamlStorage yamlLoader = new YamlStorage(this.getLogger(), this.getDataFolder());
                try {
                    yamlLoader.init();
                    Map<String, List<HistoryManager.HistoryEntry>> allHistory = yamlLoader.getAllHistory();
                    if (!allHistory.isEmpty()) {
                        sqlStorage.bulkInsert(allHistory);
                        this.getLogger().info("Migrated history for " + allHistory.size() + " players.");
                    }
                }
                catch (Exception e) {
                    this.getLogger().log(Level.SEVERE, "Failed to read history.yml for migration. It appears to be corrupted.", e);
                }
                yamlLoader.close();
                File migrated = new File(this.getDataFolder(), "history.yml.migrated");
                if (yamlFile.renameTo(migrated)) {
                    this.getLogger().info("Renamed history.yml to history.yml.migrated");
                } else {
                    this.getLogger().warning("Could not rename history.yml \u2014 please remove it manually to avoid re-migration.");
                }
            }
        }
    }

    private void printBanner() {
        String g = ChatColor.GOLD.toString();
        String y = ChatColor.YELLOW.toString();
        CommandSender console = this.getProxy().getConsole();
        console.sendMessage((BaseComponent)new TextComponent(""));
        console.sendMessage((BaseComponent)new TextComponent(g + " __  __     _     _   _   " + y + " ____   ___  "));
        console.sendMessage((BaseComponent)new TextComponent(g + "|  \\/  |   / \\   | \\ | | " + y + "/ ___| / _ \\ "));
        console.sendMessage((BaseComponent)new TextComponent(g + "| |\\/| |  / _ \\  |  \\| |" + y + "| |  _ | | | |"));
        console.sendMessage((BaseComponent)new TextComponent(g + "| |  | | / ___ \\ | |\\  |" + y + "| |_| || |_| |"));
        console.sendMessage((BaseComponent)new TextComponent(g + "|_|  |_|/_/   \\_\\|_| \\_|" + y + " \\____| \\___/ "));
        console.sendMessage((BaseComponent)new TextComponent(""));
    }

    public MangoConfig getMangoConfig() {
        return this.mangoConfig;
    }

    public ClientTracker getClientTracker() {
        return this.clientTracker;
    }

    public HistoryManager getHistoryManager() {
        return this.historyManager;
    }

    public AntiVPN getAntiVPN() {
        return this.antiVPN;
    }

    public HistoryStorage createStorageByType(String type) {
        switch (type.toLowerCase()) {
            case "yaml": {
                return new YamlStorage(this.getLogger(), this.getDataFolder());
            }
            case "sqlite": {
                return new SqlStorage(this.getLogger(), new File(this.getDataFolder(), "history.db").getAbsolutePath());
            }
            case "mysql": {
                return new SqlStorage(this.getLogger(), this.mangoConfig.getMysqlHost(), this.mangoConfig.getMysqlPort(), this.mangoConfig.getMysqlDatabase(), this.mangoConfig.getMysqlUsername(), this.mangoConfig.getMysqlPassword(), this.mangoConfig.getMysqlTablePrefix());
            }
        }
        return null;
    }

    public void reloadMangoConfig() {
        this.mangoConfig.load();
        this.getLogger().info("Mango configuration reloaded.");
    }
}

