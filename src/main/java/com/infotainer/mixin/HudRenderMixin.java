package com.infotainer.mixin;

import com.infotainer.config.ModConfig;
import com.infotainer.util.DateTimeUtil;
import com.infotainer.util.RSSFeedClient;
import com.infotainer.util.TwitchApiClient;
import com.infotainer.util.WeatherUtil;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;

/**
 * Renders the Infotainer HUD through Fabric API's HUD element registry.
 * The class name is kept from the original mixin-based implementation.
 */
public final class HudRenderMixin {
    private static final int LINE_HEIGHT = 12;

    private HudRenderMixin() {
    }

    public static void render(GuiGraphicsExtractor graphics, DeltaTracker deltaTracker) {
        Minecraft client = Minecraft.getInstance();
        if (client.gui.hud.isHidden() || client.level == null || client.gui.screen() != null) {
            return;
        }

        ModConfig.ConfigData config = ModConfig.get();
        List<String> lines = getHudLines(config);
        if (lines.isEmpty()) {
            return;
        }

        int blockWidth = 0;
        for (String line : lines) {
            blockWidth = Math.max(blockWidth, client.font.width(line));
        }
        int blockHeight = lines.size() * LINE_HEIGHT;

        ModConfig.ConfigData.HudAlignment alignment = config.alignment == null
                ? ModConfig.ConfigData.HudAlignment.TOP_LEFT
                : config.alignment;
        int column = alignment.ordinal() % 3;
        int row = alignment.ordinal() / 3;

        int blockX = switch (column) {
            case 0 -> config.hudX;
            case 1 -> (graphics.guiWidth() - blockWidth) / 2 + config.hudX;
            default -> graphics.guiWidth() - blockWidth - config.hudX;
        };
        int blockY = switch (row) {
            case 0 -> config.hudY;
            case 1 -> (graphics.guiHeight() - blockHeight) / 2 + config.hudY;
            default -> graphics.guiHeight() - blockHeight - config.hudY;
        };

        for (int i = 0; i < lines.size(); i++) {
            String line = lines.get(i);
            int lineX = switch (column) {
                case 0 -> blockX;
                case 1 -> blockX + (blockWidth - client.font.width(line)) / 2;
                default -> blockX + blockWidth - client.font.width(line);
            };
            graphics.text(client.font, line, lineX, blockY + i * LINE_HEIGHT, 0xFFFFFFFF, true);
        }
    }

    private static List<String> getHudLines(ModConfig.ConfigData config) {
        List<String> lines = new ArrayList<>();

        if (config.showDateTime) {
            lines.add(DateTimeUtil.getCurrentDateTime());
        }

        String channel = config.twitchChannelName == null ? "" : config.twitchChannelName.trim();
        if (config.showTwitchFollowers && !channel.isEmpty()) {
            long followers = TwitchApiClient.getFollowerCount(channel);
            if (followers >= 0) {
                lines.add("Followers: " + followers);
            }
        }

        if (config.showWeather) {
            lines.add(WeatherUtil.getWeatherInfo());
        }

        if (config.showRSSFeed && config.rssFeedUrl != null && !config.rssFeedUrl.isBlank()) {
            List<RSSFeedClient.RSSItem> items = RSSFeedClient.getItems(config.rssFeedUrl);
            int limit = Math.min(Math.max(0, config.maxRSSItems), items.size());
            for (int i = 0; i < limit; i++) {
                lines.add(items.get(i).title());
            }
        }

        return lines;
    }
}
