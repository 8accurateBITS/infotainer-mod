package com.infotainer.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import java.io.IOException;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import net.fabricmc.loader.api.FabricLoader;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class ModConfig {
    private static final Logger LOGGER = LoggerFactory.getLogger("infotainer");
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static ConfigData configData = new ConfigData();

    private ModConfig() {
    }

    private static Path configFile() {
        return FabricLoader.getInstance().getConfigDir().resolve("infotainer.json");
    }

    public static synchronized void load() {
        Path file = configFile();
        if (!Files.exists(file)) {
            configData = new ConfigData();
            save();
            return;
        }

        try (Reader reader = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
            ConfigData loaded = GSON.fromJson(reader, ConfigData.class);
            configData = loaded == null ? new ConfigData() : loaded;
            configData.normalize();
        } catch (IOException | RuntimeException e) {
            LOGGER.error("Could not read Infotainer config {}, using defaults", file, e);
            configData = new ConfigData();
            Path backup = file.resolveSibling(file.getFileName() + ".bak");
            try {
                Files.move(file, backup, StandardCopyOption.REPLACE_EXISTING);
                LOGGER.warn("Moved unreadable Infotainer config to {}", backup);
            } catch (IOException moveError) {
                LOGGER.error("Could not back up unreadable Infotainer config {}", file, moveError);
                return;
            }
            save();
        }
    }

    public static synchronized void save() {
        configData.normalize();
        Path file = configFile();
        Path temp = file.resolveSibling(file.getFileName() + ".tmp");
        try {
            Files.createDirectories(file.getParent());
            Files.writeString(temp, GSON.toJson(configData), StandardCharsets.UTF_8);
            try {
                Files.move(temp, file, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
            } catch (AtomicMoveNotSupportedException e) {
                Files.move(temp, file, StandardCopyOption.REPLACE_EXISTING);
            }
        } catch (IOException e) {
            LOGGER.error("Could not save Infotainer config {}", file, e);
            try {
                Files.deleteIfExists(temp);
            } catch (IOException ignored) {
                // Nothing useful left to do here.
            }
        }
    }

    public static ConfigData get() {
        return configData;
    }

    public static class ConfigData {
        // Display settings
        public boolean showDateTime = true;
        public boolean showTwitchFollowers = true;
        public boolean showWeather = true;
        public boolean showRSSFeed = true;

        // Position settings. hudX/hudY are margins from the aligned edge,
        // or offsets from the center for centered alignments.
        public int hudX = 10;
        public int hudY = 10;
        public HudAlignment alignment = HudAlignment.TOP_LEFT;

        // Twitch settings
        public String twitchChannelName = "";
        public String twitchClientId = "";
        public String twitchOAuthToken = "";

        // Time settings
        public boolean use12HourFormat = false;
        public int updateInterval = 60;

        // RSS Feed settings
        public String rssFeedUrl = "";
        public int rssUpdateInterval = 300;
        public int maxRSSItems = 5;

        public void normalize() {
            twitchChannelName = clean(twitchChannelName);
            twitchClientId = clean(twitchClientId);
            twitchOAuthToken = clean(twitchOAuthToken);
            rssFeedUrl = clean(rssFeedUrl);
            if (alignment == null) {
                alignment = HudAlignment.TOP_LEFT;
            }
            hudX = clamp(hudX, -10_000, 10_000);
            hudY = clamp(hudY, -10_000, 10_000);
            updateInterval = clamp(updateInterval, 10, 86_400);
            rssUpdateInterval = clamp(rssUpdateInterval, 30, 86_400);
            maxRSSItems = clamp(maxRSSItems, 0, 20);
        }

        private static String clean(String value) {
            return value == null ? "" : value.trim();
        }

        private static int clamp(int value, int min, int max) {
            return Math.max(min, Math.min(max, value));
        }

        public enum HudAlignment {
            TOP_LEFT,
            TOP_CENTER,
            TOP_RIGHT,
            CENTER_LEFT,
            CENTER,
            CENTER_RIGHT,
            BOTTOM_LEFT,
            BOTTOM_CENTER,
            BOTTOM_RIGHT
        }
    }
}
