/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  com.nickuc.login.api.event.bungee.auth.LoginEvent
 *  net.md_5.bungee.api.connection.ProxiedPlayer
 *  net.md_5.bungee.api.plugin.Listener
 *  net.md_5.bungee.api.plugin.Plugin
 *  net.md_5.bungee.event.EventHandler
 */
package dev.flinux.mango.listeners;

import com.nickuc.login.api.event.bungee.auth.LoginEvent;
import dev.flinux.mango.ClientTracker;
import dev.flinux.mango.MangoPlugin;
import java.util.concurrent.TimeUnit;
import net.md_5.bungee.api.connection.ProxiedPlayer;
import net.md_5.bungee.api.plugin.Listener;
import net.md_5.bungee.api.plugin.Plugin;
import net.md_5.bungee.event.EventHandler;

public class NLoginListener
implements Listener {
    private final MangoPlugin plugin;

    public NLoginListener(MangoPlugin plugin) {
        this.plugin = plugin;
    }

    @EventHandler(priority=0)
    public void onNLoginAuth(LoginEvent event) {
        ProxiedPlayer player = event.getPlayer();
        if (player != null && player.isConnected()) {
            this.plugin.getProxy().getScheduler().schedule((Plugin)this.plugin, () -> {
                if (player.isConnected()) {
                    ClientTracker.PlayerInfo info = this.plugin.getClientTracker().getPlayerInfo(player.getName());
                    String brand = info != null ? info.getBrand() : "Unknown";
                    String version = info != null ? info.getVersion() : "Unknown";
                    String origin = info != null ? info.getOrigin() : "N/A";
                    this.plugin.getHistoryManager().recordLogin(player.getName(), brand, version, origin, "??");
                }
            }, 1000L, TimeUnit.MILLISECONDS);
        }
    }
}

