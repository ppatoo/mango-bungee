/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  net.md_5.bungee.config.Configuration
 *  net.md_5.bungee.config.ConfigurationProvider
 *  net.md_5.bungee.config.YamlConfiguration
 */
package dev.flinux.mango;

import dev.flinux.mango.MangoPlugin;
import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.CopyOption;
import java.nio.file.Files;
import java.security.SecureRandom;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.logging.Level;
import java.util.stream.Collectors;
import net.md_5.bungee.config.Configuration;
import net.md_5.bungee.config.ConfigurationProvider;
import net.md_5.bungee.config.YamlConfiguration;

public class MangoConfig {
    private final MangoPlugin plugin;
    private List<String> blockedWords;
    private List<String> whitelistedUsernames;
    private List<String> blockedBrands;
    private List<String> blockedVersions;
    private List<String> blockedOrigins;
    private boolean antiVpnEnabled;
    private List<String> antiVpnWhitelistedIPs;
    private List<String> antiVpnBypassGroups;
    private boolean antiVpnDebug;
    private String kickAntiVpn;
    private String staffAntiVpn;
    private String antiVpnApiUrl;
    private List<String> antiVpnWhitelistedOrigins;
    private List<String> antiVpnOnlyWhitelistedPlayers;
    private String kickBlockedWord;
    private String kickBlockedBrand;
    private String staffBlockedWord;
    private String staffBlockedBrand;
    private String staffBlockedVersion;
    private String staffBlockedOrigin;
    private String reloadMessage;
    private String storageType;
    private String mysqlHost;
    private int mysqlPort;
    private String mysqlDatabase;
    private String mysqlUsername;
    private String mysqlPassword;
    private String mysqlTablePrefix;
    private final Map<String, String> commandMessages = new HashMap<String, String>();
    private boolean apiEnabled;
    private int apiPort;
    private String apiToken;

    public MangoConfig(MangoPlugin plugin) {
        this.plugin = plugin;
        this.blockedWords = new ArrayList<String>();
        this.whitelistedUsernames = new ArrayList<String>();
        this.blockedBrands = new ArrayList<String>();
        this.blockedVersions = new ArrayList<String>();
        this.blockedOrigins = new ArrayList<String>();
        this.antiVpnWhitelistedIPs = new ArrayList<String>();
        this.antiVpnBypassGroups = new ArrayList<String>();
        this.antiVpnWhitelistedOrigins = new ArrayList<String>();
        this.antiVpnOnlyWhitelistedPlayers = new ArrayList<String>();
    }

    public void load() {
        try {
            Configuration config;
            File configFile;
            File dataFolder = this.plugin.getDataFolder();
            if (!dataFolder.exists()) {
                dataFolder.mkdirs();
            }
            if (!(configFile = new File(dataFolder, "config.yml")).exists()) {
                try (InputStream in = this.plugin.getResourceAsStream("config.yml");){
                    if (in != null) {
                        Files.copy(in, configFile.toPath(), new CopyOption[0]);
                    }
                }
            }
            try (InputStreamReader reader = new InputStreamReader((InputStream)new FileInputStream(configFile), StandardCharsets.UTF_8);){
                config = ConfigurationProvider.getProvider(YamlConfiguration.class).load((Reader)reader);
            }
            if (this.checkUpdates(config)) {
                ConfigurationProvider.getProvider(YamlConfiguration.class).save(config, configFile);
                this.plugin.getLogger().info("[Mango] Updated config.yml with new default options.");
            }
            this.blockedWords = config.getStringList("blocked-words").stream().map(String::toLowerCase).collect(Collectors.toList());
            this.whitelistedUsernames = config.getStringList("whitelisted-usernames").stream().map(String::toLowerCase).collect(Collectors.toList());
            this.blockedBrands = config.getStringList("blocked-brands").stream().map(String::toLowerCase).collect(Collectors.toList());
            this.blockedVersions = config.getStringList("blocked-versions").stream().map(String::toLowerCase).collect(Collectors.toList());
            this.blockedOrigins = config.getStringList("blocked-origins").stream().map(String::toLowerCase).collect(Collectors.toList());
            this.antiVpnEnabled = config.getBoolean("antivpn.enabled", false);
            this.antiVpnDebug = config.getBoolean("antivpn.debug", false);
            this.antiVpnWhitelistedIPs = config.getStringList("antivpn.whitelisted-ips");
            this.antiVpnApiUrl = config.getString("antivpn.api-url", "https://ipinfo.akane.network/");
            this.antiVpnWhitelistedOrigins = config.getStringList("antivpn.whitelisted-origins");
            this.antiVpnOnlyWhitelistedPlayers = config.getStringList("antivpn.whitelisted-players").stream().map(String::toLowerCase).collect(Collectors.toList());
            List groups = config.getStringList("antivpn.bypass-groups");
            if (groups == null || groups.isEmpty()) {
                groups = config.getStringList("antivpn.whitelisted-groups");
            }
            this.antiVpnBypassGroups = groups != null ? groups.stream().map(String::toLowerCase).collect(Collectors.toList()) : new ArrayList<String>();
            this.storageType = config.getString("storage.type", "sqlite").toLowerCase();
            this.mysqlHost = config.getString("storage.mysql.host", "localhost");
            this.mysqlPort = config.getInt("storage.mysql.port", 3306);
            this.mysqlDatabase = config.getString("storage.mysql.database", "mango");
            this.mysqlUsername = config.getString("storage.mysql.username", "root");
            this.mysqlPassword = config.getString("storage.mysql.password", "");
            this.mysqlTablePrefix = config.getString("storage.mysql.table-prefix", "mango_");
            this.kickAntiVpn = this.loadKickMessage(config, "messages.antivpn.kick-message");
            this.kickBlockedWord = this.loadKickMessage(config, "messages.blocked-word.kick-message");
            this.kickBlockedBrand = this.loadKickMessage(config, "messages.blocked-brand.kick-message");
            this.staffBlockedWord = this.colorize(config.getString("messages.blocked-word.staff-message", "&6&l&oMan&e&l&ogo &f\u00bb &a%player% &fwas detected as an inappropriate username and blocked from joining."));
            this.staffBlockedBrand = this.colorize(config.getString("messages.blocked-brand.staff-message", "&6&l&oMan&e&l&ogo &f\u00bb &a%player% &ftried joining with a blocked client brand &e%brand%&f."));
            this.staffBlockedVersion = this.colorize(config.getString("messages.blocked-version.staff-message", "&6&l&oMan&e&l&ogo &f\u00bb &a%player% &ftried joining on a blocked version &e%version%&f."));
            this.staffAntiVpn = this.colorize(config.getString("messages.antivpn.staff-message", "&6&l&oMan&e&l&ogo &f\u00bb &a%player% &fwas blocked for using a VPN/Proxy &7(%reason%)&f."));
            this.staffBlockedOrigin = this.colorize(config.getString("messages.blocked-origin.staff-message", "&6&l&oMan&e&l&ogo &f\u00bb &a%player% &ftried joining from a blocked link &e%link%&f."));
            this.reloadMessage = this.colorize(config.getString("messages.reload-message", "&6&l&oMan&e&l&ogo &f\u00bb &aPlugin reloaded successfully."));
            this.plugin.getLogger().info("Loaded " + this.blockedWords.size() + " blocked words, " + this.blockedBrands.size() + " blocked brands, " + this.blockedVersions.size() + " blocked versions, " + this.blockedOrigins.size() + " blocked origins.");
            this.apiEnabled = config.getBoolean("api.enabled", false);
            this.apiPort = config.getInt("api.port", 8080);
            this.apiToken = config.getString("api.auth-token", "CHANGE_THIS_TO_A_SECURE_RANDOM_STRING_LIKE_8e2a39d4");
            if (this.apiToken.startsWith("CHANGE_THIS")) {
                this.apiToken = this.generateRandomToken();
                config.set("api.auth-token", (Object)this.apiToken);
                ConfigurationProvider.getProvider(YamlConfiguration.class).save(config, configFile);
                this.plugin.getLogger().info("[Mango] Generated secure API token for the dashboard.");
            }
            this.commandMessages.clear();
            Configuration cmdMsgSection = config.getSection("command-messages");
            if (cmdMsgSection != null) {
                String prefix = this.colorize(cmdMsgSection.getString("prefix", "\u00a76\u00a7lMango\u00a7f \u00bb "));
                this.commandMessages.put("prefix", prefix);
                for (String key : cmdMsgSection.getKeys()) {
                    if (key.equals("prefix")) continue;
                    String msg = cmdMsgSection.getString(key, "");
                    msg = msg.replace("%prefix%", prefix);
                    this.commandMessages.put(key, this.colorize(msg));
                }
            }
        }
        catch (IOException e) {
            this.plugin.getLogger().log(Level.SEVERE, "Failed to load Mango config!", e);
        }
    }

    private boolean checkUpdates(Configuration config) {
        boolean updated = false;
        if (config.get("antivpn.api-url") == null) {
            config.set("antivpn.api-url", (Object)"https://ipinfo.akane.network/");
            updated = true;
        }
        if (config.get("messages.blocked-version.kick-message") == null) {
            ArrayList<String> defaultKick = new ArrayList<String>();
            defaultKick.add("&c&l&oYour Network &f| &6&l&oMAN&e&l&oGO");
            defaultKick.add("");
            defaultKick.add("&fYour version is not supported.");
            config.set("messages.blocked-version.kick-message", defaultKick);
            updated = true;
        }
        return updated;
    }

    private String loadKickMessage(Configuration config, String path) {
        List rawList;
        Object val = null;
        if (path.contains(".")) {
            String[] parts = path.split("\\.");
            Configuration section = config;
            for (int i = 0; i < parts.length - 1; ++i) {
                if (section == null) continue;
                section = section.getSection(parts[i]);
            }
            if (section != null) {
                val = section.get(parts[parts.length - 1]);
            }
        } else {
            val = config.get(path);
        }
        if (val instanceof String) {
            return this.colorize((String)val);
        }
        if (val instanceof List && !(rawList = (List)val).isEmpty()) {
            return rawList.stream().map(o -> this.colorize(o.toString())).collect(Collectors.joining("\n"));
        }
        return this.colorize("&c&lMango &f\u00bb &fYou have been blocked.");
    }

    private String colorize(String text) {
        return text.replace('&', '\u00a7');
    }

    public List<String> getBlockedWords() {
        return this.blockedWords;
    }

    public List<String> getWhitelistedUsernames() {
        return this.whitelistedUsernames;
    }

    public List<String> getBlockedBrands() {
        return this.blockedBrands;
    }

    public List<String> getBlockedVersions() {
        return this.blockedVersions;
    }

    public List<String> getBlockedOrigins() {
        return this.blockedOrigins;
    }

    public boolean isAntiVpnEnabled() {
        return this.antiVpnEnabled;
    }

    public void setAntiVpnEnabled(boolean enabled) {
        this.antiVpnEnabled = enabled;
        this.save();
    }

    public boolean isAntiVpnDebug() {
        return this.antiVpnDebug;
    }

    public void setAntiVpnDebug(boolean debug) {
        this.antiVpnDebug = debug;
        this.save();
    }

    public List<String> getAntiVpnWhitelistedIPs() {
        return this.antiVpnWhitelistedIPs;
    }

    public List<String> getAntiVpnBypassGroups() {
        return this.antiVpnBypassGroups;
    }

    public String getKickAntiVpn() {
        return this.kickAntiVpn;
    }

    public String getStaffAntiVpn() {
        return this.staffAntiVpn;
    }

    public String getAntiVpnApiUrl() {
        return this.antiVpnApiUrl;
    }

    public List<String> getAntiVpnWhitelistedOrigins() {
        return this.antiVpnWhitelistedOrigins;
    }

    public List<String> getAntiVpnOnlyWhitelistedPlayers() {
        return this.antiVpnOnlyWhitelistedPlayers;
    }

    public String getStorageType() {
        return this.storageType;
    }

    public String getMysqlHost() {
        return this.mysqlHost;
    }

    public int getMysqlPort() {
        return this.mysqlPort;
    }

    public String getMysqlDatabase() {
        return this.mysqlDatabase;
    }

    public String getMysqlUsername() {
        return this.mysqlUsername;
    }

    public String getMysqlPassword() {
        return this.mysqlPassword;
    }

    public String getMysqlTablePrefix() {
        return this.mysqlTablePrefix;
    }

    public String getKickBlockedWord() {
        return this.kickBlockedWord;
    }

    public String getKickBlockedBrand() {
        return this.kickBlockedBrand;
    }

    public String getKickBlockedVersion() {
        return this.kickBlockedBrand;
    }

    public String getKickBlockedOrigin() {
        return this.kickBlockedBrand;
    }

    public boolean isApiEnabled() {
        return this.apiEnabled;
    }

    public int getApiPort() {
        return this.apiPort;
    }

    public String getApiToken() {
        return this.apiToken;
    }

    public String getStaffBlockedWord() {
        return this.staffBlockedWord;
    }

    public String getStaffBlockedBrand() {
        return this.staffBlockedBrand;
    }

    public String getStaffBlockedVersion() {
        return this.staffBlockedVersion;
    }

    public String getStaffBlockedOrigin() {
        return this.staffBlockedOrigin;
    }

    public String getReloadMessage() {
        return this.reloadMessage;
    }

    public String getMsg(String key, String defaultValue, String ... replacements) {
        String msg = this.commandMessages.getOrDefault(key, this.colorize(defaultValue));
        int i = 0;
        while (i + 1 < replacements.length) {
            msg = msg.replace(replacements[i], replacements[i + 1]);
            i += 2;
        }
        return msg;
    }

    public String getPrefix() {
        return this.commandMessages.getOrDefault("prefix", "\u00a76\u00a7lMango\u00a7f \u00bb ");
    }

    public boolean addBlockedBrand(String brand) {
        String lower = brand.toLowerCase();
        if (this.blockedBrands.contains(lower)) {
            return false;
        }
        this.blockedBrands.add(lower);
        this.save();
        return true;
    }

    public boolean removeBlockedBrand(String brand) {
        boolean removed = this.blockedBrands.remove(brand.toLowerCase());
        if (removed) {
            this.save();
        }
        return removed;
    }

    public boolean addBlockedOrigin(String origin) {
        String lower = origin.toLowerCase();
        if (this.blockedOrigins.contains(lower)) {
            return false;
        }
        this.blockedOrigins.add(lower);
        this.save();
        return true;
    }

    public boolean removeBlockedOrigin(String origin) {
        boolean removed = this.blockedOrigins.remove(origin.toLowerCase());
        if (removed) {
            this.save();
        }
        return removed;
    }

    public boolean addBlockedWord(String word) {
        String lower = word.toLowerCase();
        if (this.blockedWords.contains(lower)) {
            return false;
        }
        this.blockedWords.add(lower);
        this.save();
        return true;
    }

    public boolean removeBlockedWord(String word) {
        boolean removed = this.blockedWords.remove(word.toLowerCase());
        if (removed) {
            this.save();
        }
        return removed;
    }

    private void save() {
        try {
            File configFile = new File(this.plugin.getDataFolder(), "config.yml");
            Configuration config = ConfigurationProvider.getProvider(YamlConfiguration.class).load(configFile);
            config.set("blocked-words", this.blockedWords);
            config.set("blocked-brands", this.blockedBrands);
            config.set("blocked-origins", this.blockedOrigins);
            config.set("storage.mysql.password", (Object)this.mysqlPassword);
            config.set("storage.mysql.table-prefix", (Object)this.mysqlTablePrefix);
            config.set("api.enabled", (Object)this.apiEnabled);
            config.set("api.port", (Object)this.apiPort);
            config.set("api.auth-token", (Object)this.apiToken);
            config.set("antivpn.api-url", (Object)this.antiVpnApiUrl);
            config.set("antivpn.whitelisted-origins", this.antiVpnWhitelistedOrigins);
            config.set("antivpn.whitelisted-players", this.antiVpnOnlyWhitelistedPlayers);
            ConfigurationProvider.getProvider(YamlConfiguration.class).save(config, configFile);
        }
        catch (IOException e) {
            this.plugin.getLogger().log(Level.SEVERE, "Failed to load/save config for manual update!", e);
        }
    }

    private String generateRandomToken() {
        SecureRandom random = new SecureRandom();
        byte[] bytes = new byte[16];
        random.nextBytes(bytes);
        StringBuilder sb = new StringBuilder();
        for (byte b : bytes) {
            sb.append(String.format("%02x", b));
        }
        return sb.toString();
    }

    public void addAntiVpnWhitelist(String player) {
        String lower = player.toLowerCase();
        if (!this.antiVpnOnlyWhitelistedPlayers.contains(lower)) {
            this.antiVpnOnlyWhitelistedPlayers.add(lower);
            this.save();
        }
    }

    public void removeAntiVpnWhitelist(String player) {
        if (this.antiVpnOnlyWhitelistedPlayers.remove(player.toLowerCase())) {
            this.save();
        }
    }
}

