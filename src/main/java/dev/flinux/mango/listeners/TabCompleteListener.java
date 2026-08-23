/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  net.md_5.bungee.api.CommandSender
 *  net.md_5.bungee.api.connection.ProxiedPlayer
 *  net.md_5.bungee.api.event.TabCompleteEvent
 *  net.md_5.bungee.api.plugin.Listener
 *  net.md_5.bungee.event.EventHandler
 */
package dev.flinux.mango.listeners;

import dev.flinux.mango.MangoPlugin;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import net.md_5.bungee.api.CommandSender;
import net.md_5.bungee.api.connection.ProxiedPlayer;
import net.md_5.bungee.api.event.TabCompleteEvent;
import net.md_5.bungee.api.plugin.Listener;
import net.md_5.bungee.event.EventHandler;

public class TabCompleteListener
implements Listener {
    private final MangoPlugin plugin;
    private static final List<String> SUBCOMMANDS = Arrays.asList("list", "lookup", "history", "stats", "search", "add", "remove", "migrate", "vpn", "reload");
    private static final List<String> ADD_REMOVE_TYPES = Arrays.asList("brand", "link", "word");
    private static final List<String> STORAGE_TYPES = Arrays.asList("yaml", "sqlite", "mysql");

    public TabCompleteListener(MangoPlugin plugin) {
        this.plugin = plugin;
    }

    @EventHandler
    public void onTabComplete(TabCompleteEvent event) {
        ProxiedPlayer player;
        String cursor = event.getCursor();
        if (!cursor.toLowerCase().startsWith("/mango ")) {
            return;
        }
        if (event.getSender() instanceof ProxiedPlayer && !(player = (ProxiedPlayer)event.getSender()).hasPermission("mango.command")) {
            return;
        }
        String[] parts = cursor.substring(1).split(" ", -1);
        List<Object> suggestions = new ArrayList();
        if (parts.length == 2) {
            String partial = parts[1].toLowerCase();
            suggestions = SUBCOMMANDS.stream().filter(s -> s.startsWith(partial)).collect(Collectors.toList());
        } else if (parts.length >= 3) {
            String sub;
            switch (sub = parts[1].toLowerCase()) {
                case "lookup": {
                    if (parts.length != 3) break;
                    suggestions = this.matchPlayers(parts[2]);
                    break;
                }
                case "history": {
                    if (parts.length != 3) break;
                    suggestions = this.matchPlayers(parts[2]);
                    break;
                }
                case "search": {
                    if (parts.length != 3) break;
                    suggestions = this.matchBrands(parts[2]);
                    break;
                }
                case "migrate": {
                    if (parts.length != 3 && parts.length != 4) break;
                    String partial = parts[parts.length - 1].toLowerCase();
                    suggestions = STORAGE_TYPES.stream().filter(s -> s.startsWith(partial)).collect(Collectors.toList());
                    break;
                }
                case "add": 
                case "remove": {
                    if (parts.length == 3) {
                        String partial = parts[2].toLowerCase();
                        suggestions = ADD_REMOVE_TYPES.stream().filter(s -> s.startsWith(partial)).collect(Collectors.toList());
                        break;
                    }
                    if (parts.length != 4 || !sub.equals("remove")) break;
                    String type = parts[2].toLowerCase();
                    String partial = parts[3].toLowerCase();
                    suggestions = this.matchBlockedValues(type, partial);
                    break;
                }
                case "vpn": {
                    if (parts.length == 3) {
                        String partial = parts[2].toLowerCase();
                        suggestions = Arrays.asList("check", "toggle", "clearcache").stream().filter(s -> s.startsWith(partial)).collect(Collectors.toList());
                        break;
                    }
                    if (parts.length != 4 || !parts[2].equalsIgnoreCase("check")) break;
                    suggestions = this.matchPlayers(parts[3]);
                }
            }
        }
        if (!suggestions.isEmpty()) {
            event.getSuggestions().clear();
            event.getSuggestions().addAll(suggestions);
        }
    }

    private List<String> matchPlayers(String partial) {
        String partialLower = partial.toLowerCase();
        return this.plugin.getProxy().getPlayers().stream().map(CommandSender::getName).filter(name -> name.toLowerCase().startsWith(partialLower)).sorted().collect(Collectors.toList());
    }

    private List<String> matchBrands(String partial) {
        String partialLower = partial.toLowerCase();
        LinkedHashSet<String> brands = new LinkedHashSet<String>();
        for (Map.Entry<String, List<String>> entry : this.plugin.getClientTracker().getPlayersByBrand().entrySet()) {
            brands.add(entry.getKey());
        }
        return brands.stream().filter(b -> b.toLowerCase().startsWith(partialLower)).sorted().collect(Collectors.toList());
    }

    private List<String> matchBlockedValues(String type, String partial) {
        List<String> values;
        switch (type) {
            case "brand": {
                values = this.plugin.getMangoConfig().getBlockedBrands();
                break;
            }
            case "link": {
                values = this.plugin.getMangoConfig().getBlockedOrigins();
                break;
            }
            case "word": {
                values = this.plugin.getMangoConfig().getBlockedWords();
                break;
            }
            default: {
                return Collections.emptyList();
            }
        }
        return values.stream().filter(v -> v.startsWith(partial)).sorted().collect(Collectors.toList());
    }
}

