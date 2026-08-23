/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  net.md_5.bungee.api.ChatColor
 *  net.md_5.bungee.api.CommandSender
 *  net.md_5.bungee.api.chat.BaseComponent
 *  net.md_5.bungee.api.chat.ClickEvent
 *  net.md_5.bungee.api.chat.ClickEvent$Action
 *  net.md_5.bungee.api.chat.ComponentBuilder
 *  net.md_5.bungee.api.chat.HoverEvent
 *  net.md_5.bungee.api.chat.HoverEvent$Action
 *  net.md_5.bungee.api.chat.TextComponent
 *  net.md_5.bungee.api.chat.hover.content.Content
 *  net.md_5.bungee.api.chat.hover.content.Text
 *  net.md_5.bungee.api.connection.ProxiedPlayer
 *  net.md_5.bungee.api.plugin.Command
 */
package dev.flinux.mango.commands;

import dev.flinux.mango.AntiVPN;
import dev.flinux.mango.ClientTracker;
import dev.flinux.mango.HistoryManager;
import dev.flinux.mango.MangoConfig;
import dev.flinux.mango.MangoPlugin;
import dev.flinux.mango.storage.HistoryStorage;
import dev.flinux.mango.storage.SqlStorage;
import dev.flinux.mango.storage.YamlStorage;
import java.net.InetSocketAddress;
import java.net.SocketAddress;
import java.util.Arrays;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.md_5.bungee.api.ChatColor;
import net.md_5.bungee.api.CommandSender;
import net.md_5.bungee.api.chat.BaseComponent;
import net.md_5.bungee.api.chat.ClickEvent;
import net.md_5.bungee.api.chat.ComponentBuilder;
import net.md_5.bungee.api.chat.HoverEvent;
import net.md_5.bungee.api.chat.TextComponent;
import net.md_5.bungee.api.chat.hover.content.Content;
import net.md_5.bungee.api.chat.hover.content.Text;
import net.md_5.bungee.api.connection.ProxiedPlayer;
import net.md_5.bungee.api.plugin.Command;

public class MangoCommand
extends Command {
    private final MangoPlugin plugin;

    public MangoCommand(MangoPlugin plugin) {
        super("mango", "mango.command", new String[0]);
        this.plugin = plugin;
    }

    public void execute(CommandSender sender, String[] args) {
        MangoConfig cfg = this.plugin.getMangoConfig();
        if (args.length == 0) {
            String p = cfg.getPrefix();
            sender.sendMessage((BaseComponent)new TextComponent(p + String.valueOf(ChatColor.YELLOW) + "/mango list" + String.valueOf(ChatColor.GRAY) + " - List players by client"));
            sender.sendMessage((BaseComponent)new TextComponent(p + String.valueOf(ChatColor.YELLOW) + "/mango lookup <player>" + String.valueOf(ChatColor.GRAY) + " - Look up a player's client info"));
            sender.sendMessage((BaseComponent)new TextComponent(p + String.valueOf(ChatColor.YELLOW) + "/mango history <player> [page]" + String.valueOf(ChatColor.GRAY) + " - View login & block history"));
            sender.sendMessage((BaseComponent)new TextComponent(p + String.valueOf(ChatColor.YELLOW) + "/mango stats" + String.valueOf(ChatColor.GRAY) + " - View server-wide statistics"));
            sender.sendMessage((BaseComponent)new TextComponent(p + String.valueOf(ChatColor.YELLOW) + "/mango search <brand>" + String.valueOf(ChatColor.GRAY) + " - Find players by client brand"));
            sender.sendMessage((BaseComponent)new TextComponent(p + String.valueOf(ChatColor.YELLOW) + "/mango add <brand|link|word> <value>" + String.valueOf(ChatColor.GRAY) + " - Block a brand, link, or word"));
            sender.sendMessage((BaseComponent)new TextComponent(p + String.valueOf(ChatColor.YELLOW) + "/mango remove <brand|link|word> <value>" + String.valueOf(ChatColor.GRAY) + " - Unblock a brand, link, or word"));
            sender.sendMessage((BaseComponent)new TextComponent(p + String.valueOf(ChatColor.YELLOW) + "/mango migrate <from> <to>" + String.valueOf(ChatColor.GRAY) + " - Migrate history (yaml/sqlite/mysql)"));
            sender.sendMessage((BaseComponent)new TextComponent(p + String.valueOf(ChatColor.YELLOW) + "/mango vpn <check|toggle|clearcache>" + String.valueOf(ChatColor.GRAY) + " - Anti-VPN management"));
            sender.sendMessage((BaseComponent)new TextComponent(p + String.valueOf(ChatColor.YELLOW) + "/mango reload" + String.valueOf(ChatColor.GRAY) + " - Reload configuration"));
            return;
        }
        String sub = args[0].toLowerCase();
        if (sub.equals("list")) {
            this.handleList(sender);
        } else if (sub.equals("lookup")) {
            this.handleLookup(sender, args);
        } else if (sub.equals("history")) {
            this.handleHistory(sender, args);
        } else if (sub.equals("stats")) {
            this.handleStats(sender);
        } else if (sub.equals("search")) {
            this.handleSearch(sender, args);
        } else if (sub.equals("add")) {
            this.handleAdd(sender, args);
        } else if (sub.equals("remove")) {
            this.handleRemove(sender, args);
        } else if (sub.equals("vpn")) {
            this.handleVpn(sender, args);
        } else if (sub.equals("migrate")) {
            this.handleMigrate(sender, args);
        } else if (sub.equals("reload")) {
            this.handleReload(sender);
        } else {
            sender.sendMessage((BaseComponent)new TextComponent(String.valueOf(ChatColor.RED) + "Unknown subcommand. Use /mango for help."));
        }
    }

    private MangoConfig cfg() {
        return this.plugin.getMangoConfig();
    }

    private void handleList(CommandSender sender) {
        ClientTracker tracker = this.plugin.getClientTracker();
        Map<String, List<String>> grouped = tracker.getPlayersByBrand();
        if (grouped.isEmpty()) {
            sender.sendMessage((BaseComponent)new TextComponent(this.cfg().getMsg("list-empty", "&6&lMango&f \u00bb &7No tracked players online.", new String[0])));
            return;
        }
        sender.sendMessage((BaseComponent)new TextComponent(this.cfg().getMsg("list-header", "&6&lMango&f \u00bb &aOnline players by client:", new String[0])));
        for (Map.Entry<String, List<String>> entry : grouped.entrySet()) {
            String brand = entry.getKey();
            String players = String.join((CharSequence)(String.valueOf(ChatColor.GRAY) + ", " + String.valueOf(ChatColor.WHITE)), (Iterable<? extends CharSequence>)entry.getValue());
            sender.sendMessage((BaseComponent)new TextComponent(String.valueOf(ChatColor.YELLOW) + "[" + brand + "]" + String.valueOf(ChatColor.GRAY) + ": " + String.valueOf(ChatColor.WHITE) + players));
        }
    }

    private void handleLookup(CommandSender sender, String[] args) {
        ProxiedPlayer proxied;
        if (args.length < 2) {
            sender.sendMessage((BaseComponent)new TextComponent(String.valueOf(ChatColor.RED) + "Usage: /mango lookup <player>"));
            return;
        }
        String target = args[1];
        ClientTracker.PlayerInfo info = this.plugin.getClientTracker().getPlayerInfo(target);
        if (info == null) {
            sender.sendMessage((BaseComponent)new TextComponent(this.cfg().getMsg("lookup-not-found", "&6&lMango&f \u00bb &cPlayer '%player%' is not online or not tracked.", "%player%", target)));
            return;
        }
        sender.sendMessage((BaseComponent)new TextComponent(this.cfg().getMsg("lookup-header", "&6&lMango&f \u00bb &aPlayer lookup for &f%player%&a:", "%player%", info.getUsername())));
        sender.sendMessage((BaseComponent)new TextComponent(String.valueOf(ChatColor.GRAY) + "  Username: " + String.valueOf(ChatColor.WHITE) + info.getUsername()));
        sender.sendMessage((BaseComponent)new TextComponent(String.valueOf(ChatColor.GRAY) + "  UUID: " + String.valueOf(ChatColor.WHITE) + info.getUuid()));
        sender.sendMessage((BaseComponent)new TextComponent(String.valueOf(ChatColor.GRAY) + "  Client: " + String.valueOf(ChatColor.WHITE) + info.getBrand()));
        if (info.getVersion() != null) {
            sender.sendMessage((BaseComponent)new TextComponent(String.valueOf(ChatColor.GRAY) + "  Version: " + String.valueOf(ChatColor.WHITE) + info.getVersion()));
        }
        if (info.getOrigin() != null) {
            sender.sendMessage((BaseComponent)new TextComponent(String.valueOf(ChatColor.GRAY) + "  Link: " + String.valueOf(ChatColor.WHITE) + info.getOrigin()));
        }
        if ((proxied = this.plugin.getProxy().getPlayer(info.getUsername())) != null) {
            if (proxied.getServer() != null) {
                sender.sendMessage((BaseComponent)new TextComponent(String.valueOf(ChatColor.GRAY) + "  Server: " + String.valueOf(ChatColor.WHITE) + proxied.getServer().getInfo().getName()));
            }
            if (this.plugin.getAntiVPN() != null && this.plugin.getMangoConfig().isAntiVpnEnabled()) {
                AntiVPN.VPNResult result = this.plugin.getAntiVPN().check(proxied.getSocketAddress());
                if (result.blocked()) {
                    sender.sendMessage((BaseComponent)new TextComponent(String.valueOf(ChatColor.GRAY) + "  VPN/Proxy: " + String.valueOf(ChatColor.RED) + "Yes"));
                } else {
                    sender.sendMessage((BaseComponent)new TextComponent(String.valueOf(ChatColor.GRAY) + "  VPN/Proxy: " + String.valueOf(ChatColor.GREEN) + "No"));
                }
            }
        }
    }

    private void handleReload(CommandSender sender) {
        if (!sender.hasPermission("mango.reload")) {
            sender.sendMessage((BaseComponent)new TextComponent(this.cfg().getMsg("no-permission", "&cYou do not have permission to do that.", new String[0])));
            return;
        }
        this.plugin.reloadMangoConfig();
        sender.sendMessage((BaseComponent)new TextComponent(this.plugin.getMangoConfig().getReloadMessage()));
    }

    private void handleHistory(CommandSender sender, String[] args) {
        if (args.length < 2) {
            sender.sendMessage((BaseComponent)new TextComponent(String.valueOf(ChatColor.RED) + "Usage: /mango history <player> [page]"));
            return;
        }
        String target = args[1];
        int page = 1;
        if (args.length >= 3) {
            try {
                page = Integer.parseInt(args[2]);
                if (page < 1) {
                    page = 1;
                }
            }
            catch (NumberFormatException e) {
                sender.sendMessage((BaseComponent)new TextComponent(String.valueOf(ChatColor.RED) + "Invalid page number."));
                return;
            }
        }
        HistoryManager historyManager = this.plugin.getHistoryManager();
        int totalPages = historyManager.getTotalPages(target);
        int totalEntries = historyManager.getStorage().getTotalEntries(target);
        List<HistoryManager.HistoryEntry> entries = historyManager.getPage(target, page);
        if (totalEntries == 0) {
            sender.sendMessage((BaseComponent)new TextComponent(this.cfg().getMsg("history-empty", "&6&lMango&f \u00bb &7No history found for &f%player%&7.", "%player%", target)));
            return;
        }
        if (entries.isEmpty()) {
            sender.sendMessage((BaseComponent)new TextComponent(this.cfg().getMsg("history-page-invalid", "&cPage %page% does not exist. Total pages: %totalpages%", "%page%", String.valueOf(page), "%totalpages%", String.valueOf(totalPages))));
            return;
        }
        ClientTracker.PlayerInfo currentInfo = this.plugin.getClientTracker().getPlayerInfo(target);
        sender.sendMessage((BaseComponent)new TextComponent(this.cfg().getMsg("history-header", "&6&lMango&f \u00bb &aHistory for &f%player% &7(page %page%/%totalpages%)", "%player%", target, "%page%", String.valueOf(page), "%totalpages%", String.valueOf(totalPages))));
        sender.sendMessage((BaseComponent)new TextComponent(""));
        for (HistoryManager.HistoryEntry entry : entries) {
            if (entry.isBlocked()) {
                sender.sendMessage((BaseComponent)new TextComponent(String.valueOf(ChatColor.RED) + String.valueOf(ChatColor.BOLD) + "\u2718 BLOCKED" + String.valueOf(ChatColor.GRAY) + " - " + String.valueOf(ChatColor.WHITE) + (entry.getBrand() != null ? entry.getBrand() : "Unknown") + (String)(entry.getCountry() != null ? String.valueOf(ChatColor.GRAY) + " (" + String.valueOf(ChatColor.WHITE) + entry.getCountry() + String.valueOf(ChatColor.GRAY) + ")" : "")));
                sender.sendMessage((BaseComponent)new TextComponent(String.valueOf(ChatColor.GRAY) + "  Attempted: " + String.valueOf(ChatColor.WHITE) + entry.getLastLogin()));
                if (entry.getOrigin() != null) {
                    sender.sendMessage((BaseComponent)new TextComponent(String.valueOf(ChatColor.GRAY) + "  Link: " + String.valueOf(ChatColor.WHITE) + entry.getOrigin()));
                }
                sender.sendMessage((BaseComponent)new TextComponent(String.valueOf(ChatColor.GRAY) + "  Reason: " + String.valueOf(ChatColor.RED) + entry.getBlockReason()));
            } else {
                boolean isOnlineWithThis;
                String brandName = entry.getBrand() != null ? entry.getBrand() : "Unknown";
                sender.sendMessage((BaseComponent)new TextComponent(String.valueOf(ChatColor.YELLOW) + String.valueOf(ChatColor.BOLD) + brandName + (String)(entry.getCountry() != null ? String.valueOf(ChatColor.GRAY) + " (" + String.valueOf(ChatColor.WHITE) + entry.getCountry() + String.valueOf(ChatColor.GRAY) + ")" : "")));
                boolean bl = isOnlineWithThis = currentInfo != null && entry.matches(currentInfo.getBrand(), currentInfo.getOrigin());
                if (isOnlineWithThis) {
                    sender.sendMessage((BaseComponent)new TextComponent(this.cfg().getMsg("history-online-now", "&7  Last login: &a(online now)", new String[0])));
                } else {
                    sender.sendMessage((BaseComponent)new TextComponent(String.valueOf(ChatColor.GRAY) + "  Last login: " + String.valueOf(ChatColor.WHITE) + entry.getLastLogin()));
                }
                if (entry.getOrigin() != null) {
                    sender.sendMessage((BaseComponent)new TextComponent(String.valueOf(ChatColor.GRAY) + "  Link: " + String.valueOf(ChatColor.WHITE) + entry.getOrigin()));
                }
            }
            sender.sendMessage((BaseComponent)new TextComponent(""));
        }
        this.buildPageNavigation(sender, target, page, totalPages);
    }

    private void buildPageNavigation(CommandSender sender, String target, int page, int totalPages) {
        if (totalPages <= 1) {
            return;
        }
        ComponentBuilder builder = new ComponentBuilder("");
        if (page > 1) {
            String prevText = this.cfg().getMsg("page-prev", "&e[<< Previous Page]", new String[0]);
            TextComponent prev = new TextComponent(prevText);
            prev.setClickEvent(new ClickEvent(ClickEvent.Action.RUN_COMMAND, "/mango history " + target + " " + (page - 1)));
            prev.setHoverEvent(new HoverEvent(HoverEvent.Action.SHOW_TEXT, new Content[]{new Text(String.valueOf(ChatColor.GRAY) + "Click to go to page " + (page - 1))}));
            builder.append((BaseComponent)prev);
        }
        if (page > 1 && page < totalPages) {
            builder.append((BaseComponent)new TextComponent("  "));
        }
        if (page < totalPages) {
            String nextText = this.cfg().getMsg("page-next", "&e[Next Page >>]", new String[0]);
            TextComponent next = new TextComponent(nextText);
            next.setClickEvent(new ClickEvent(ClickEvent.Action.RUN_COMMAND, "/mango history " + target + " " + (page + 1)));
            next.setHoverEvent(new HoverEvent(HoverEvent.Action.SHOW_TEXT, new Content[]{new Text(String.valueOf(ChatColor.GRAY) + "Click to go to page " + (page + 1))}));
            builder.append((BaseComponent)next);
        }
        sender.sendMessage(builder.create());
    }

    private void handleStats(CommandSender sender) {
        HistoryManager historyManager = this.plugin.getHistoryManager();
        ClientTracker tracker = this.plugin.getClientTracker();
        sender.sendMessage((BaseComponent)new TextComponent(this.cfg().getMsg("stats-header", "&6&lMango&f \u00bb &aServer Statistics", new String[0])));
        sender.sendMessage((BaseComponent)new TextComponent(""));
        sender.sendMessage((BaseComponent)new TextComponent(String.valueOf(ChatColor.GRAY) + "  Online (tracked): " + String.valueOf(ChatColor.WHITE) + tracker.getOnlineCount()));
        sender.sendMessage((BaseComponent)new TextComponent(String.valueOf(ChatColor.GRAY) + "  Unique players seen: " + String.valueOf(ChatColor.WHITE) + historyManager.getTotalUniquePlayers()));
        sender.sendMessage((BaseComponent)new TextComponent(String.valueOf(ChatColor.GRAY) + "  Total blocked attempts: " + String.valueOf(ChatColor.RED) + historyManager.getTotalBlockedAttempts()));
        Map<String, Integer> popularity = historyManager.getBrandPopularity();
        if (!popularity.isEmpty()) {
            sender.sendMessage((BaseComponent)new TextComponent(""));
            sender.sendMessage((BaseComponent)new TextComponent(String.valueOf(ChatColor.YELLOW) + "  Client Breakdown:"));
            int total = popularity.values().stream().mapToInt(Integer::intValue).sum();
            int javaCount = 0;
            int eaglerCount = 0;
            for (Map.Entry<String, Integer> entry2 : popularity.entrySet()) {
                String brand = entry2.getKey().toLowerCase();
                if (brand.contains("java") || brand.contains("vanilla") || brand.contains("pending")) {
                    javaCount += entry2.getValue().intValue();
                    continue;
                }
                eaglerCount += entry2.getValue().intValue();
            }
            double javaPercent = total > 0 ? (double)javaCount * 100.0 / (double)total : 0.0;
            double eaglerPercent = total > 0 ? (double)eaglerCount * 100.0 / (double)total : 0.0;
            sender.sendMessage((BaseComponent)new TextComponent(String.valueOf(ChatColor.GRAY) + "    Java/Standard: " + String.valueOf(ChatColor.WHITE) + javaCount + " (" + String.format("%.1f", javaPercent) + "%)"));
            sender.sendMessage((BaseComponent)new TextComponent(String.valueOf(ChatColor.GRAY) + "    Eaglercraft: " + String.valueOf(ChatColor.WHITE) + eaglerCount + " (" + String.format("%.1f", eaglerPercent) + "%)"));
            sender.sendMessage((BaseComponent)new TextComponent(""));
            sender.sendMessage((BaseComponent)new TextComponent(String.valueOf(ChatColor.YELLOW) + "  Top Clients:"));
            popularity.entrySet().stream().sorted(Map.Entry.comparingByValue().reversed()).limit(10L).forEach(entry -> sender.sendMessage((BaseComponent)new TextComponent(String.valueOf(ChatColor.GRAY) + "    " + String.valueOf(ChatColor.WHITE) + (String)entry.getKey() + String.valueOf(ChatColor.GRAY) + " - " + String.valueOf(ChatColor.WHITE) + String.valueOf(entry.getValue()) + " player(s)")));
        }
    }

    private void handleSearch(CommandSender sender, String[] args) {
        if (args.length < 2) {
            sender.sendMessage((BaseComponent)new TextComponent(String.valueOf(ChatColor.RED) + "Usage: /mango search <brand>"));
            return;
        }
        String query = this.joinArgs(args, 1);
        List<ClientTracker.PlayerInfo> onlineResults = this.plugin.getClientTracker().searchByBrand(query);
        Map<String, List<HistoryManager.HistoryEntry>> historyResults = this.plugin.getHistoryManager().searchHistoryByBrand(query);
        if (onlineResults.isEmpty() && historyResults.isEmpty()) {
            sender.sendMessage((BaseComponent)new TextComponent(this.cfg().getMsg("search-empty", "&6&lMango&f \u00bb &7No players found matching '&f%query%&7'.", "%query%", query)));
            return;
        }
        sender.sendMessage((BaseComponent)new TextComponent(this.cfg().getMsg("search-header", "&6&lMango&f \u00bb &aSearch results for '&f%query%&a':", "%query%", query)));
        if (!onlineResults.isEmpty()) {
            sender.sendMessage((BaseComponent)new TextComponent(""));
            sender.sendMessage((BaseComponent)new TextComponent(String.valueOf(ChatColor.GREEN) + String.valueOf(ChatColor.BOLD) + "Online Now" + String.valueOf(ChatColor.GRAY) + " (" + onlineResults.size() + ")"));
            for (ClientTracker.PlayerInfo playerInfo : onlineResults) {
                String line = String.valueOf(ChatColor.WHITE) + "  " + playerInfo.getUsername() + String.valueOf(ChatColor.GRAY) + " - " + String.valueOf(ChatColor.YELLOW) + playerInfo.getBrand();
                if (playerInfo.getOrigin() != null) {
                    line = line + String.valueOf(ChatColor.GRAY) + " (" + String.valueOf(ChatColor.WHITE) + playerInfo.getOrigin() + String.valueOf(ChatColor.GRAY) + ")";
                }
                sender.sendMessage((BaseComponent)new TextComponent(line));
            }
        }
        if (!historyResults.isEmpty()) {
            HashSet<String> onlineNames = new HashSet<String>();
            for (ClientTracker.PlayerInfo info : onlineResults) {
                onlineNames.add(info.getUsername().toLowerCase());
            }
            LinkedHashMap<String, List<HistoryManager.HistoryEntry>> linkedHashMap = new LinkedHashMap<String, List<HistoryManager.HistoryEntry>>();
            for (Map.Entry<String, List<HistoryManager.HistoryEntry>> entry : historyResults.entrySet()) {
                if (onlineNames.contains(entry.getKey())) continue;
                linkedHashMap.put(entry.getKey(), entry.getValue());
            }
            if (!linkedHashMap.isEmpty()) {
                sender.sendMessage((BaseComponent)new TextComponent(""));
                sender.sendMessage((BaseComponent)new TextComponent(String.valueOf(ChatColor.GRAY) + String.valueOf(ChatColor.BOLD) + "History" + String.valueOf(ChatColor.GRAY) + " (" + linkedHashMap.size() + " player(s))"));
                for (Map.Entry<String, List<HistoryManager.HistoryEntry>> entry : linkedHashMap.entrySet()) {
                    HistoryManager.HistoryEntry firstMatch = entry.getValue().get(0);
                    String line = String.valueOf(ChatColor.WHITE) + "  " + entry.getKey() + String.valueOf(ChatColor.GRAY) + " - " + String.valueOf(ChatColor.YELLOW) + firstMatch.getBrand() + String.valueOf(ChatColor.GRAY) + " (last: " + String.valueOf(ChatColor.WHITE) + firstMatch.getLastLogin() + String.valueOf(ChatColor.GRAY) + ")";
                    sender.sendMessage((BaseComponent)new TextComponent(line));
                }
            }
        }
    }

    /*
     * WARNING - Removed try catching itself - possible behaviour change.
     */
    private void handleMigrate(CommandSender sender, String[] args) {
        if (!sender.hasPermission("mango.manage")) {
            sender.sendMessage((BaseComponent)new TextComponent(this.cfg().getMsg("no-permission", "&cYou do not have permission to do that.", new String[0])));
            return;
        }
        if (args.length < 3) {
            sender.sendMessage((BaseComponent)new TextComponent(String.valueOf(ChatColor.RED) + "Usage: /mango migrate <from> <to>"));
            sender.sendMessage((BaseComponent)new TextComponent(String.valueOf(ChatColor.GRAY) + "  Storage types: yaml, sqlite, mysql"));
            return;
        }
        String fromType = args[1].toLowerCase();
        String toType = args[2].toLowerCase();
        List<String> validTypes = Arrays.asList("yaml", "sqlite", "mysql");
        if (!validTypes.contains(fromType) || !validTypes.contains(toType)) {
            sender.sendMessage((BaseComponent)new TextComponent(String.valueOf(ChatColor.RED) + "Invalid storage type. Valid types: yaml, sqlite, mysql"));
            return;
        }
        if (fromType.equals(toType)) {
            sender.sendMessage((BaseComponent)new TextComponent(this.cfg().getPrefix() + String.valueOf(ChatColor.RED) + "Source and target storage types cannot be the same."));
            return;
        }
        sender.sendMessage((BaseComponent)new TextComponent(this.cfg().getPrefix() + String.valueOf(ChatColor.YELLOW) + "Migrating from " + fromType + " to " + toType + "..."));
        HistoryStorage source = this.plugin.createStorageByType(fromType);
        HistoryStorage target = this.plugin.createStorageByType(toType);
        if (source == null || target == null) {
            sender.sendMessage((BaseComponent)new TextComponent(this.cfg().getPrefix() + String.valueOf(ChatColor.RED) + "Failed to create storage instances."));
            return;
        }
        try {
            Map<String, List<HistoryManager.HistoryEntry>> allHistory;
            source.init();
            target.init();
            if (source instanceof SqlStorage) {
                SqlStorage sqlSource = (SqlStorage)source;
                allHistory = sqlSource.getAllHistory();
            } else if (source instanceof YamlStorage) {
                YamlStorage yamlSource = (YamlStorage)source;
                allHistory = yamlSource.getAllHistory();
            } else {
                sender.sendMessage((BaseComponent)new TextComponent(this.cfg().getPrefix() + String.valueOf(ChatColor.RED) + "Unsupported source storage type."));
                return;
            }
            if (allHistory.isEmpty()) {
                sender.sendMessage((BaseComponent)new TextComponent(this.cfg().getPrefix() + String.valueOf(ChatColor.YELLOW) + "No history data found in " + fromType + " storage."));
                return;
            }
            if (target instanceof SqlStorage) {
                SqlStorage sqlTarget = (SqlStorage)target;
                sqlTarget.bulkInsert(allHistory);
            } else if (target instanceof YamlStorage) {
                YamlStorage yamlTarget = (YamlStorage)target;
                yamlTarget.bulkInsert(allHistory);
            }
            int playerCount = allHistory.size();
            int entryCount = allHistory.values().stream().mapToInt(List::size).sum();
            sender.sendMessage((BaseComponent)new TextComponent(this.cfg().getPrefix() + String.valueOf(ChatColor.GREEN) + "Migration complete! Transferred " + String.valueOf(ChatColor.WHITE) + entryCount + String.valueOf(ChatColor.GREEN) + " entries for " + String.valueOf(ChatColor.WHITE) + playerCount + String.valueOf(ChatColor.GREEN) + " players."));
            sender.sendMessage((BaseComponent)new TextComponent(this.cfg().getPrefix() + String.valueOf(ChatColor.GRAY) + "Remember to update storage.type in config.yml and restart if needed."));
        }
        catch (Exception e) {
            sender.sendMessage((BaseComponent)new TextComponent(this.cfg().getPrefix() + String.valueOf(ChatColor.RED) + "Migration failed: " + e.getMessage()));
            this.plugin.getLogger().severe("[Mango] Migration failed: " + e.getMessage());
        }
        finally {
            source.close();
            target.close();
        }
    }

    private void handleAdd(CommandSender sender, String[] args) {
        boolean success;
        if (!sender.hasPermission("mango.manage")) {
            sender.sendMessage((BaseComponent)new TextComponent(this.cfg().getMsg("no-permission", "&cYou do not have permission to do that.", new String[0])));
            return;
        }
        if (args.length < 3) {
            sender.sendMessage((BaseComponent)new TextComponent(String.valueOf(ChatColor.RED) + "Usage: /mango add <brand|link|word> <value>"));
            return;
        }
        String type = args[1].toLowerCase();
        String value = this.joinArgs(args, 2);
        switch (type) {
            case "brand": {
                success = this.plugin.getMangoConfig().addBlockedBrand(value);
                break;
            }
            case "link": {
                success = this.plugin.getMangoConfig().addBlockedOrigin(value);
                break;
            }
            case "word": {
                success = this.plugin.getMangoConfig().addBlockedWord(value);
                break;
            }
            default: {
                sender.sendMessage((BaseComponent)new TextComponent(String.valueOf(ChatColor.RED) + "Invalid type. Use: brand, link, or word."));
                return;
            }
        }
        if (success) {
            sender.sendMessage((BaseComponent)new TextComponent(this.cfg().getMsg("add-success", "&6&lMango&f \u00bb &aAdded %type%: &f%value%", "%type%", type, "%value%", value)));
        } else {
            sender.sendMessage((BaseComponent)new TextComponent(this.cfg().getMsg("add-already-exists", "&6&lMango&f \u00bb &cThat %type% is already blocked.", "%type%", type)));
        }
    }

    private void handleRemove(CommandSender sender, String[] args) {
        boolean success;
        if (!sender.hasPermission("mango.manage")) {
            sender.sendMessage((BaseComponent)new TextComponent(this.cfg().getMsg("no-permission", "&cYou do not have permission to do that.", new String[0])));
            return;
        }
        if (args.length < 3) {
            sender.sendMessage((BaseComponent)new TextComponent(String.valueOf(ChatColor.RED) + "Usage: /mango remove <brand|link|word> <value>"));
            return;
        }
        String type = args[1].toLowerCase();
        String value = this.joinArgs(args, 2);
        switch (type) {
            case "brand": {
                success = this.plugin.getMangoConfig().removeBlockedBrand(value);
                break;
            }
            case "link": {
                success = this.plugin.getMangoConfig().removeBlockedOrigin(value);
                break;
            }
            case "word": {
                success = this.plugin.getMangoConfig().removeBlockedWord(value);
                break;
            }
            default: {
                sender.sendMessage((BaseComponent)new TextComponent(String.valueOf(ChatColor.RED) + "Invalid type. Use: brand, link, or word."));
                return;
            }
        }
        if (success) {
            sender.sendMessage((BaseComponent)new TextComponent(this.cfg().getMsg("remove-success", "&6&lMango&f \u00bb &aRemoved %type%: &f%value%", "%type%", type, "%value%", value)));
        } else {
            sender.sendMessage((BaseComponent)new TextComponent(this.cfg().getMsg("remove-not-found", "&6&lMango&f \u00bb &cThat %type% was not found in the blocked list.", "%type%", type)));
        }
    }

    private String joinArgs(String[] args, int startIndex) {
        StringBuilder sb = new StringBuilder();
        for (int i = startIndex; i < args.length; ++i) {
            if (i > startIndex) {
                sb.append(" ");
            }
            sb.append(args[i]);
        }
        return sb.toString();
    }

    private void handleVpn(CommandSender sender, String[] args) {
        if (!sender.hasPermission("mango.manage")) {
            sender.sendMessage((BaseComponent)new TextComponent(this.cfg().getMsg("no-permission", "&cYou do not have permission to do that.", new String[0])));
            return;
        }
        if (args.length < 2) {
            sender.sendMessage((BaseComponent)new TextComponent(String.valueOf(ChatColor.RED) + "Usage: /mango vpn <check|toggle|clearcache|whitelist|unwhitelist> [IP/Player]"));
            return;
        }
        String action = args[1].toLowerCase();
        String prefix = String.valueOf(ChatColor.GOLD) + String.valueOf(ChatColor.BOLD) + "Mango" + String.valueOf(ChatColor.WHITE) + " \u00bb ";
        if (action.equals("check")) {
            if (args.length < 3) {
                sender.sendMessage((BaseComponent)new TextComponent(String.valueOf(ChatColor.RED) + "Usage: /mango vpn check <IP/Player>"));
                return;
            }
            String target = args[2];
            SocketAddress address = null;
            ProxiedPlayer player = this.plugin.getProxy().getPlayer(target);
            if (player != null) {
                address = player.getSocketAddress();
            } else {
                try {
                    address = new InetSocketAddress(target, 0);
                }
                catch (Exception e) {
                    sender.sendMessage((BaseComponent)new TextComponent(String.valueOf(ChatColor.RED) + "Invalid IP address."));
                    return;
                }
            }
            sender.sendMessage((BaseComponent)new TextComponent(prefix + String.valueOf(ChatColor.GRAY) + "Checking VPN status for " + String.valueOf(ChatColor.WHITE) + target + String.valueOf(ChatColor.GRAY) + "..."));
            AntiVPN.VPNResult result = this.plugin.getAntiVPN().check(address);
            if (result.blocked()) {
                sender.sendMessage((BaseComponent)new TextComponent(prefix + String.valueOf(ChatColor.RED) + "Detected as VPN/Proxy! (" + result.reason() + ")"));
            } else {
                sender.sendMessage((BaseComponent)new TextComponent(prefix + String.valueOf(ChatColor.GREEN) + "Not a VPN."));
            }
        } else if (action.equals("toggle")) {
            boolean enabled = !this.cfg().isAntiVpnEnabled();
            this.cfg().setAntiVpnEnabled(enabled);
            sender.sendMessage((BaseComponent)new TextComponent(prefix + String.valueOf(ChatColor.GRAY) + "Anti-VPN is now " + (enabled ? String.valueOf(ChatColor.GREEN) + "ENABLED" : String.valueOf(ChatColor.RED) + "DISABLED") + String.valueOf(ChatColor.GRAY) + "."));
        } else if (action.equals("clearcache")) {
            this.plugin.getAntiVPN().clearCache();
            sender.sendMessage((BaseComponent)new TextComponent(prefix + String.valueOf(ChatColor.GREEN) + "Anti-VPN cache cleared."));
        } else if (action.equals("whitelist")) {
            if (args.length < 3) {
                sender.sendMessage((BaseComponent)new TextComponent(String.valueOf(ChatColor.RED) + "Usage: /mango vpn whitelist <player>"));
                return;
            }
            this.plugin.getMangoConfig().addAntiVpnWhitelist(args[2]);
            sender.sendMessage((BaseComponent)new TextComponent(prefix + String.valueOf(ChatColor.GREEN) + "Added " + String.valueOf(ChatColor.WHITE) + args[2] + String.valueOf(ChatColor.GREEN) + " to Anti-VPN whitelist."));
        } else if (action.equals("unwhitelist")) {
            if (args.length < 3) {
                sender.sendMessage((BaseComponent)new TextComponent(String.valueOf(ChatColor.RED) + "Usage: /mango vpn unwhitelist <player>"));
                return;
            }
            this.plugin.getMangoConfig().removeAntiVpnWhitelist(args[2]);
            sender.sendMessage((BaseComponent)new TextComponent(prefix + String.valueOf(ChatColor.GREEN) + "Removed " + String.valueOf(ChatColor.WHITE) + args[2] + String.valueOf(ChatColor.GREEN) + " from Anti-VPN whitelist."));
        } else {
            sender.sendMessage((BaseComponent)new TextComponent(String.valueOf(ChatColor.RED) + "Unknown VPN sub-action."));
        }
    }
}

