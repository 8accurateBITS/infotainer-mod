package com.infotainer.util;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.infotainer.config.ModConfig;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.atomic.AtomicBoolean;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Fetches Twitch follower counts in the background. The HUD render thread
 * only ever reads the cached value, so a slow network can never freeze
 * the game.
 */
public final class TwitchApiClient {
    private static final Logger LOGGER = LoggerFactory.getLogger("infotainer");
    private static final String TWITCH_API_URL = "https://api.twitch.tv/helix";
    private static final HttpClient HTTP_CLIENT = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(10))
            .build();
    private static final AtomicBoolean FETCH_IN_FLIGHT = new AtomicBoolean(false);

    private static volatile long lastFollowerCount = -1;
    private static volatile long lastAttemptTime = 0;
    private static volatile String lastRequestKey = "";

    private TwitchApiClient() {
    }

    public static void initialize() {
        // The HTTP client is created statically; kept for API compatibility.
    }

    /**
     * Returns the last known follower count, or -1 if none is known yet.
     * Triggers an asynchronous refresh when the cached value is stale.
     */
    public static long getFollowerCount(String channelName) {
        ModConfig.ConfigData config = ModConfig.get();
        String channel = normalizeChannel(channelName);
        String clientId = config.twitchClientId == null ? "" : config.twitchClientId.trim();
        String token = config.twitchOAuthToken == null ? "" : config.twitchOAuthToken.trim();

        if (channel.isEmpty() || clientId.isEmpty() || token.isEmpty()) {
            lastFollowerCount = -1;
            lastRequestKey = "";
            return -1;
        }

        String requestKey = channel + "\n" + clientId + "\n" + token.hashCode();
        if (!requestKey.equals(lastRequestKey)) {
            lastRequestKey = requestKey;
            lastFollowerCount = -1;
            lastAttemptTime = 0;
        }

        long now = System.currentTimeMillis();
        long intervalMillis = Math.max(10, config.updateInterval) * 1000L;
        if (now - lastAttemptTime >= intervalMillis && FETCH_IN_FLIGHT.compareAndSet(false, true)) {
            lastAttemptTime = now;
            CompletableFuture
                    .supplyAsync(() -> fetchFollowerCount(channel, clientId, token))
                    .whenComplete((count, error) -> {
                        FETCH_IN_FLIGHT.set(false);
                        if (error != null) {
                            LOGGER.warn("Could not fetch Twitch follower count for {}", channel, error);
                        } else if (count != null && count >= 0 && requestKey.equals(lastRequestKey)) {
                            lastFollowerCount = count;
                        }
                    });
        }

        return lastFollowerCount;
    }

    private static long fetchFollowerCount(String channel, String clientId, String token) {
        String userId = fetchUserId(channel, clientId, token);
        if (userId == null) {
            return -1;
        }

        JsonObject json = getJson(
                "/channels/followers?broadcaster_id=" + encode(userId), clientId, token);
        if (json == null) {
            return -1;
        }
        JsonElement total = json.get("total");
        return total != null && total.isJsonPrimitive() ? total.getAsLong() : -1;
    }

    private static String fetchUserId(String channel, String clientId, String token) {
        JsonObject json = getJson("/users?login=" + encode(channel), clientId, token);
        if (json == null || !json.has("data") || !json.get("data").isJsonArray()
                || json.getAsJsonArray("data").isEmpty()) {
            return null;
        }
        JsonElement id = json.getAsJsonArray("data").get(0).getAsJsonObject().get("id");
        return id == null ? null : id.getAsString();
    }

    private static JsonObject getJson(String path, String clientId, String token) {
        try {
            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(TWITCH_API_URL + path))
                    .timeout(Duration.ofSeconds(15))
                    .header("Authorization", "Bearer " + token)
                    .header("Client-ID", clientId)
                    .GET()
                    .build();
            HttpResponse<String> response =
                    HTTP_CLIENT.send(request, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
            if (response.statusCode() != 200) {
                LOGGER.warn("Twitch API request {} failed with HTTP {}", path, response.statusCode());
                return null;
            }
            JsonElement parsed = JsonParser.parseString(response.body());
            return parsed.isJsonObject() ? parsed.getAsJsonObject() : null;
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return null;
        } catch (Exception e) {
            LOGGER.warn("Twitch API request {} failed", path, e);
            return null;
        }
    }

    private static String normalizeChannel(String channelName) {
        if (channelName == null) {
            return "";
        }
        String channel = channelName.trim();
        if (channel.startsWith("@")) {
            channel = channel.substring(1);
        }
        int slash = channel.lastIndexOf('/');
        if (slash >= 0) {
            channel = channel.substring(slash + 1);
        }
        return channel.trim();
    }

    private static String encode(String value) {
        return URLEncoder.encode(value, StandardCharsets.UTF_8);
    }
}
