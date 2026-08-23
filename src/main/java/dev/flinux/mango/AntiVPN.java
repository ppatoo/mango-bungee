/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  com.google.gson.JsonObject
 *  com.google.gson.JsonParser
 */
package dev.flinux.mango;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import dev.flinux.mango.MangoPlugin;
import java.net.InetSocketAddress;
import java.net.SocketAddress;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.logging.Level;
import java.util.logging.Logger;

public class AntiVPN {
    private static final Duration TIMEOUT = Duration.ofSeconds(5L);
    private final MangoPlugin plugin;
    private final Logger logger;
    private final HttpClient httpClient;
    private final Map<String, CacheEntry> cache = new ConcurrentHashMap<String, CacheEntry>();

    public AntiVPN(MangoPlugin plugin) {
        this.plugin = plugin;
        this.logger = plugin.getLogger();
        this.httpClient = HttpClient.newBuilder().connectTimeout(TIMEOUT).build();
    }

    public VPNResult check(SocketAddress address) {
        if (!(address instanceof InetSocketAddress)) {
            return new VPNResult(false, null, "??");
        }
        InetSocketAddress inet = (InetSocketAddress)address;
        String ip = inet.getAddress().getHostAddress();
        CacheEntry cached = this.cache.get(ip);
        if (cached != null && !cached.isExpired()) {
            return cached.result;
        }
        try {
            String[] flagsToCheck;
            String apiUrl = this.plugin.getMangoConfig().getAntiVpnApiUrl();
            HttpRequest request = HttpRequest.newBuilder().uri(URI.create(apiUrl + ip)).timeout(TIMEOUT).GET().build();
            HttpResponse<String> response = this.httpClient.send(request, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() != 200) {
                this.logger.warning("[Mango] AntiVPN API returned status " + response.statusCode() + " for IP " + ip);
                return new VPNResult(false, null, "??");
            }
            JsonObject json = JsonParser.parseString((String)response.body()).getAsJsonObject();
            String country = "??";
            if (json.has("country")) {
                country = json.get("country").getAsString();
            } else if (json.has("countryCode")) {
                country = json.get("countryCode").getAsString();
            }
            JsonObject threat = json.getAsJsonObject("threat");
            if (threat == null) {
                threat = json;
            }
            ArrayList<String> reasons = new ArrayList<String>();
            for (String flag : flagsToCheck = new String[]{"is_vpn", "is_proxy", "is_tor", "is_datacenter", "is_anonymous", "is_known_attacker", "is_known_abuser", "is_threat", "is_bogon"}) {
                if (!threat.has(flag) || !threat.get(flag).getAsBoolean()) continue;
                String readableReason = flag.replace("is_", "").replace("_", " ");
                reasons.add(readableReason);
            }
            VPNResult result = !reasons.isEmpty() ? new VPNResult(true, String.join((CharSequence)", ", reasons), country) : new VPNResult(false, null, country);
            this.cache.put(ip, new CacheEntry(result, System.currentTimeMillis() + 600000L));
            return result;
        }
        catch (Exception e) {
            this.logger.log(Level.WARNING, "[Mango] AntiVPN API request failed for IP " + ip, e);
            return new VPNResult(false, null, "??");
        }
    }

    public void clearCache() {
        this.cache.clear();
    }

    public record VPNResult(boolean blocked, String reason, String country) {
    }

    private record CacheEntry(VPNResult result, long expiresAt) {
        boolean isExpired() {
            return System.currentTimeMillis() > this.expiresAt;
        }
    }
}

