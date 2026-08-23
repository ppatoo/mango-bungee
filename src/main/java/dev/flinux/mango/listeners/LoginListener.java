/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  net.lax1dude.eaglercraft.backend.server.api.EnumWebSocketHeader
 *  net.lax1dude.eaglercraft.backend.server.api.IEaglerLoginConnection
 *  net.lax1dude.eaglercraft.backend.server.api.bungee.event.EaglercraftLoginEvent
 *  net.luckperms.api.LuckPermsProvider
 *  net.luckperms.api.model.user.User
 *  net.luckperms.api.node.NodeType
 *  net.luckperms.api.query.QueryOptions
 *  net.md_5.bungee.api.chat.BaseComponent
 *  net.md_5.bungee.api.chat.TextComponent
 *  net.md_5.bungee.api.connection.PendingConnection
 *  net.md_5.bungee.api.connection.ProxiedPlayer
 *  net.md_5.bungee.api.event.LoginEvent
 *  net.md_5.bungee.api.event.PlayerDisconnectEvent
 *  net.md_5.bungee.api.event.PluginMessageEvent
 *  net.md_5.bungee.api.event.PostLoginEvent
 *  net.md_5.bungee.api.plugin.Listener
 *  net.md_5.bungee.api.plugin.Plugin
 *  net.md_5.bungee.event.EventHandler
 */
package dev.flinux.mango.listeners;

import dev.flinux.mango.AntiVPN;
import dev.flinux.mango.ClientTracker;
import dev.flinux.mango.HistoryManager;
import dev.flinux.mango.MangoConfig;
import dev.flinux.mango.MangoPlugin;
import java.net.InetSocketAddress;
import java.net.SocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.Collections;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;
import java.util.logging.Logger;
import net.lax1dude.eaglercraft.backend.server.api.EnumWebSocketHeader;
import net.lax1dude.eaglercraft.backend.server.api.IEaglerLoginConnection;
import net.lax1dude.eaglercraft.backend.server.api.bungee.event.EaglercraftLoginEvent;
import net.luckperms.api.LuckPermsProvider;
import net.luckperms.api.model.user.User;
import net.luckperms.api.node.NodeType;
import net.luckperms.api.query.QueryOptions;
import net.md_5.bungee.api.chat.BaseComponent;
import net.md_5.bungee.api.chat.TextComponent;
import net.md_5.bungee.api.connection.PendingConnection;
import net.md_5.bungee.api.connection.ProxiedPlayer;
import net.md_5.bungee.api.event.LoginEvent;
import net.md_5.bungee.api.event.PlayerDisconnectEvent;
import net.md_5.bungee.api.event.PluginMessageEvent;
import net.md_5.bungee.api.event.PostLoginEvent;
import net.md_5.bungee.api.plugin.Listener;
import net.md_5.bungee.api.plugin.Plugin;
import net.md_5.bungee.event.EventHandler;

public class LoginListener
implements Listener {
    private final MangoPlugin plugin;
    private final Set<UUID> eaglerChecked = Collections.newSetFromMap(new ConcurrentHashMap());

    public LoginListener(MangoPlugin plugin) {
        this.plugin = plugin;
    }

    @EventHandler(priority=32)
    public void onEaglercraftLogin(EaglercraftLoginEvent event) {
        String vpnBlock;
        SocketAddress address;
        UUID playerUUID;
        AntiVPN.VPNResult vpnResult;
        if (event.isCancelled()) {
            return;
        }
        MangoConfig config = this.plugin.getMangoConfig();
        Logger logger = this.plugin.getLogger();
        IEaglerLoginConnection connection = event.getLoginConnection();
        String username = event.getProfileUsername();
        String brand = connection.getEaglerBrandString();
        String version = connection.getEaglerVersionString();
        String origin = connection.getWebSocketHeader(EnumWebSocketHeader.HEADER_ORIGIN);
        String blockedWord = this.checkBlockedUsername(config, username);
        if (blockedWord != null) {
            logger.info("[Mango] Blocked player '" + username + "' \u2014 username contains blocked word: " + blockedWord);
            event.setKickMessage(config.getKickBlockedWord());
            this.notifyStaff(config.getStaffBlockedWord().replace("%player%", username));
            this.plugin.getHistoryManager().recordBlock(username, brand, version, origin, "??", "Blocked word: " + blockedWord);
            return;
        }
        if (brand != null) {
            String brandLower = brand.toLowerCase();
            List<String> blockedBrands = config.getBlockedBrands();
            for (String blocked : blockedBrands) {
                if (!brandLower.contains(blocked)) continue;
                logger.info("[Mango] Blocked player '" + username + "' \u2014 blocked client brand: " + brand);
                event.setKickMessage(config.getKickBlockedBrand());
                this.notifyStaff(config.getStaffBlockedBrand().replace("%player%", username).replace("%brand%", brand));
                this.plugin.getHistoryManager().recordBlock(username, brand, version, origin, "??", "Blocked brand: " + brand);
                return;
            }
        }
        if (version != null) {
            String versionLower = version.toLowerCase();
            List<String> blockedVersions = config.getBlockedVersions();
            for (String blocked : blockedVersions) {
                if (!versionLower.contains(blocked)) continue;
                logger.info("[Mango] Blocked player '" + username + "' \u2014 blocked client version: " + version);
                event.setKickMessage(config.getKickBlockedVersion());
                this.notifyStaff(config.getStaffBlockedVersion().replace("%player%", username).replace("%version%", version));
                this.plugin.getHistoryManager().recordBlock(username, brand, version, origin, "??", "Blocked version: " + version);
                return;
            }
        }
        if (origin != null) {
            String originLower = origin.toLowerCase();
            List<String> blockedOrigins = config.getBlockedOrigins();
            for (String blocked : blockedOrigins) {
                if (!originLower.contains(blocked)) continue;
                logger.info("[Mango] Blocked player '" + username + "' \u2014 blocked origin: " + origin);
                event.setKickMessage(config.getKickBlockedOrigin());
                this.notifyStaff(config.getStaffBlockedOrigin().replace("%player%", username).replace("%link%", origin));
                this.plugin.getHistoryManager().recordBlock(username, brand, version, origin, "??", "Blocked origin: " + origin);
                return;
            }
        }
        String country = (vpnResult = this.checkAntiVPN(config, logger, username, playerUUID = event.getProfileUUID(), address = connection.getPlayerAddress(), origin)) != null ? vpnResult.country() : "??";
        String string = vpnBlock = vpnResult != null && vpnResult.blocked() ? vpnResult.reason() : null;
        if (vpnBlock != null) {
            event.setKickMessage(config.getKickAntiVpn());
            this.notifyStaff(config.getStaffAntiVpn().replace("%player%", username).replace("%reason%", vpnBlock));
            this.plugin.getHistoryManager().recordBlock(username, brand, version, origin, country, "AntiVPN: " + vpnBlock);
            return;
        }
        if (playerUUID != null) {
            this.eaglerChecked.add(playerUUID);
        }
        String uuid = playerUUID != null ? playerUUID.toString() : "N/A";
        this.plugin.getClientTracker().track(username, uuid, brand, version, origin);
        this.plugin.getHistoryManager().recordLogin(username, brand, version, origin, country);
    }

    @EventHandler(priority=32)
    public void onLogin(LoginEvent event) {
        String vpnBlock;
        if (event.isCancelled()) {
            return;
        }
        PendingConnection conn = event.getConnection();
        String username = conn.getName();
        UUID playerUUID = conn.getUniqueId();
        if (playerUUID != null && this.eaglerChecked.remove(playerUUID)) {
            return;
        }
        MangoConfig config = this.plugin.getMangoConfig();
        Logger logger = this.plugin.getLogger();
        String blockedWord = this.checkBlockedUsername(config, username);
        if (blockedWord != null) {
            logger.info("[Mango] Blocked player '" + username + "' \u2014 username contains blocked word: " + blockedWord);
            event.setCancelReason(new BaseComponent[]{new TextComponent(config.getKickBlockedWord())});
            event.setCancelled(true);
            this.notifyStaff(config.getStaffBlockedWord().replace("%player%", username));
            this.plugin.getHistoryManager().recordBlock(username, null, null, null, "??", "Blocked word: " + blockedWord);
            return;
        }
        SocketAddress address = conn.getSocketAddress();
        AntiVPN.VPNResult vpnResult = this.checkAntiVPN(config, logger, username, playerUUID, address, null);
        String country = vpnResult != null ? vpnResult.country() : "??";
        String string = vpnBlock = vpnResult != null && vpnResult.blocked() ? vpnResult.reason() : null;
        if (vpnBlock != null) {
            event.setCancelReason(new BaseComponent[]{new TextComponent(config.getKickAntiVpn())});
            event.setCancelled(true);
            this.notifyStaff(config.getStaffAntiVpn().replace("%player%", username).replace("%reason%", vpnBlock));
            this.plugin.getHistoryManager().recordBlock(username, null, null, null, country, "AntiVPN: " + vpnBlock);
            return;
        }
        String uuidStr = playerUUID != null ? playerUUID.toString() : "N/A";
        String friendlyVersion = this.getFriendlyVersion(conn.getVersion());
        this.plugin.getClientTracker().track(username, uuidStr, "Java (Pending)", friendlyVersion, "N/A");
        this.plugin.getHistoryManager().recordLogin(username, "Java (Pending)", friendlyVersion, "N/A", country);
    }

    private String getFriendlyVersion(int protocol) {
        if (protocol >= 767) {
            return "1.21.x";
        }
        if (protocol >= 765) {
            return "1.20.5+";
        }
        if (protocol >= 762) {
            return "1.20.x";
        }
        if (protocol >= 759) {
            return "1.19.x";
        }
        if (protocol >= 757) {
            return "1.18.x";
        }
        if (protocol >= 755) {
            return "1.17.x";
        }
        if (protocol >= 735) {
            return "1.16.x";
        }
        if (protocol >= 573) {
            return "1.15.x";
        }
        if (protocol >= 477) {
            return "1.14.x";
        }
        if (protocol >= 393) {
            return "1.13.x";
        }
        if (protocol >= 335) {
            return "1.12.x";
        }
        if (protocol >= 315) {
            return "1.11.x";
        }
        if (protocol >= 210) {
            return "1.10.x";
        }
        if (protocol >= 107) {
            return "1.9.x";
        }
        if (protocol == 47) {
            return "1.8.x";
        }
        return "Unknown (" + protocol + ")";
    }

    @EventHandler
    public void onPlayerDisconnect(PlayerDisconnectEvent event) {
        this.plugin.getClientTracker().untrack(event.getPlayer().getName());
    }

    @EventHandler
    public void onPostLogin(PostLoginEvent event) {
        ProxiedPlayer player = event.getPlayer();
        if (this.eaglerChecked.contains(player.getUniqueId())) {
            return;
        }
        if (this.plugin.getProxy().getPluginManager().getPlugin("nLogin") != null) {
            return;
        }
        this.plugin.getProxy().getScheduler().schedule((Plugin)this.plugin, () -> {
            ClientTracker.PlayerInfo info;
            if (player.isConnected() && (info = this.plugin.getClientTracker().getPlayerInfo(player.getName())) != null) {
                String country = "??";
                List<HistoryManager.HistoryEntry> history = this.plugin.getHistoryManager().getHistory(player.getName());
                if (!history.isEmpty()) {
                    country = history.get(0).getCountry();
                }
                this.plugin.getHistoryManager().recordLogin(player.getName(), info.getBrand(), null, null, country);
            }
        }, 1500L, TimeUnit.MILLISECONDS);
    }

    @EventHandler
    public void onPluginMessage(PluginMessageEvent event) {
        if ((event.getTag().equals("minecraft:brand") || event.getTag().equals("MC|Brand")) && event.getSender() instanceof ProxiedPlayer) {
            ProxiedPlayer player = (ProxiedPlayer)event.getSender();
            String brand = new String(event.getData(), StandardCharsets.UTF_8);
            if (!brand.isEmpty() && brand.charAt(0) < ' ') {
                brand = brand.substring(1);
            }
            this.plugin.getClientTracker().updateBrand(player.getName(), brand);
        }
    }

    private String checkBlockedUsername(MangoConfig config, String username) {
        String usernameLower = username.toLowerCase();
        if (config.getWhitelistedUsernames().contains(usernameLower)) {
            return null;
        }
        for (String word : config.getBlockedWords()) {
            if (!usernameLower.contains(word)) continue;
            return word;
        }
        return null;
    }

    private AntiVPN.VPNResult checkAntiVPN(MangoConfig config, Logger logger, String username, UUID playerUUID, SocketAddress address, String origin) {
        String ip;
        if (this.plugin.getAntiVPN() == null) {
            return new AntiVPN.VPNResult(false, null, "??");
        }
        if (username != null && config.getAntiVpnOnlyWhitelistedPlayers().contains(username.toLowerCase())) {
            if (config.isAntiVpnDebug()) {
                logger.info("[Mango] " + username + " bypassed AntiVPN due to username whitelist.");
            }
            return new AntiVPN.VPNResult(false, null, "??");
        }
        if (origin != null) {
            String originLower = origin.toLowerCase();
            for (String allowed : config.getAntiVpnWhitelistedOrigins()) {
                if (!originLower.contains(allowed.toLowerCase())) continue;
                if (config.isAntiVpnDebug()) {
                    logger.info("[Mango] " + username + " bypassed AntiVPN due to origin whitelist: " + origin);
                }
                return new AntiVPN.VPNResult(false, null, "??");
            }
        }
        if (!config.isAntiVpnEnabled()) {
            return new AntiVPN.VPNResult(false, null, "??");
        }
        List<String> bypassGroups = config.getAntiVpnBypassGroups();
        if (username != null) {
            try {
                User lpUser;
                CompletableFuture uuidFuture = LuckPermsProvider.get().getUserManager().lookupUniqueId(username);
                UUID lpUuid = null;
                try {
                    lpUuid = (UUID)uuidFuture.get(1500L, TimeUnit.MILLISECONDS);
                }
                catch (Exception exception) {
                    // empty catch block
                }
                if (lpUuid == null) {
                    lpUuid = playerUUID;
                }
                if (lpUuid != null && (lpUser = (User)LuckPermsProvider.get().getUserManager().loadUser(lpUuid).get(2L, TimeUnit.SECONDS)) != null) {
                    QueryOptions queryOptions = LuckPermsProvider.get().getContextManager().getStaticQueryOptions();
                    if (lpUser.getCachedData().getPermissionData(queryOptions).checkPermission("mango.bypass.vpn").asBoolean()) {
                        return new AntiVPN.VPNResult(false, null, "??");
                    }
                    String primaryGroup = lpUser.getPrimaryGroup().toLowerCase();
                    if (bypassGroups.contains(primaryGroup)) {
                        return new AntiVPN.VPNResult(false, null, "??");
                    }
                    boolean inGroup = lpUser.getNodes(NodeType.INHERITANCE).stream().map(n -> n.getGroupName().toLowerCase()).anyMatch(bypassGroups::contains);
                    if (inGroup) {
                        return new AntiVPN.VPNResult(false, null, "??");
                    }
                }
            }
            catch (Exception uuidFuture) {
                // empty catch block
            }
        }
        if (address instanceof InetSocketAddress) {
            InetSocketAddress inet = (InetSocketAddress)address;
            v0 = inet.getAddress().getHostAddress();
        } else {
            v0 = ip = null;
        }
        if (ip != null && config.getAntiVpnWhitelistedIPs().contains(ip)) {
            return new AntiVPN.VPNResult(false, null, "??");
        }
        return this.plugin.getAntiVPN().check(address);
    }

    private void notifyStaff(String message) {
        TextComponent component = new TextComponent(message);
        for (ProxiedPlayer player : this.plugin.getProxy().getPlayers()) {
            if (!player.hasPermission("mango.notify")) continue;
            player.sendMessage((BaseComponent)component);
        }
    }
}

