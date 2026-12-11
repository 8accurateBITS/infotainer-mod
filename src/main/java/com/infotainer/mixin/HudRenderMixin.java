package com.infotainer.mixin;

import com.infotainer.config.ModConfig;
import com.infotainer.util.DateTimeUtil;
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
    private HudRenderMixin() {
    }

    public static void render(GuiGraphicsExtractor graphics, DeltaTracker deltaTracker) {
        Minecraft client = Minecraft.getInstance();
        if (client.gui.hud.isHidden() || client.level == null) {
            return;
        }

        ModConfig.ConfigData config = ModConfig.get();
        int lineHeight = 12;
        int x = config.hudX;
        int y = config.hudY;

        List<String> lines = getHudLines(config);
        for (int i = 0; i < lines.size(); i++) {
            String line = lines.get(i);
            if (line != null && !line.isEmpty()) {
                graphics.text(client.font, line, x, y + (i * lineHeight), 0xFFFFFFFF, true);
            }
        }
    }

    private static List<String> getHudLines(ModConfig.ConfigData config) {
        List<String> lines = new ArrayList<>();

        if (config.showDateTime) {
            lines.add(DateTimeUtil.getCurrentDateTime());
        }

        if (config.showTwitchFollowers && !config.twitchChannelName.isEmpty()) {
            long followers = TwitchApiClient.getFollowerCount(config.twitchChannelName);
            if (followers >= 0) {
                lines.add("Followers: " + followers);
            }
        }

        if (config.showWeather) {
            lines.add(WeatherUtil.getWeatherInfo());
        }

        return lines;
    }
}
