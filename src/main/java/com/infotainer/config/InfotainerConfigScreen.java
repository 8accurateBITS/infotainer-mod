package com.infotainer.config;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.util.FormattedCharSequence;

public class InfotainerConfigScreen extends Screen {
    private final Screen parent;
    private EditBox twitchChannelInput;
    private EditBox twitchClientIdInput;
    private EditBox twitchTokenInput;
    private EditBox rssFeedUrlInput;
    private EditBox hudXInput;
    private EditBox hudYInput;

    // Layout values recomputed in init(), used when drawing labels.
    private int contentLeft;
    private int columnWidth;
    private int fieldsTop;

    public InfotainerConfigScreen(Screen parent) {
        super(Component.literal("Infotainer Settings"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        super.init();
        ModConfig.ConfigData config = ModConfig.get();

        // Preserve unsaved edits when the screen is resized and init() runs again.
        String channel = valueOr(twitchChannelInput, config.twitchChannelName);
        String clientId = valueOr(twitchClientIdInput, config.twitchClientId);
        String token = valueOr(twitchTokenInput, config.twitchOAuthToken);
        String rssUrl = valueOr(rssFeedUrlInput, config.rssFeedUrl);
        String hudX = valueOr(hudXInput, String.valueOf(config.hudX));
        String hudY = valueOr(hudYInput, String.valueOf(config.hudY));

        int contentWidth = Math.min(440, Math.max(200, this.width - 16));
        contentLeft = (this.width - contentWidth) / 2;
        columnWidth = (contentWidth - 8) / 2;
        int rightColumn = contentLeft + columnWidth + 8;
        fieldsTop = 26;
        int fieldRowHeight = 34;

        twitchChannelInput = addField(contentLeft, fieldsTop, "Twitch Channel", channel);
        twitchClientIdInput = addField(contentLeft, fieldsTop + fieldRowHeight, "Twitch Client ID", clientId);
        twitchTokenInput = addField(contentLeft, fieldsTop + 2 * fieldRowHeight, "OAuth Token", token);
        twitchTokenInput.setMaxLength(512);
        // Mask the token on screen; the stored value stays unchanged.
        twitchTokenInput.addFormatter((text, offset) ->
                FormattedCharSequence.forward("*".repeat(text.length()), Style.EMPTY));

        rssFeedUrlInput = addField(rightColumn, fieldsTop, "RSS Feed URL", rssUrl);
        rssFeedUrlInput.setMaxLength(512);
        hudXInput = addField(rightColumn, fieldsTop + fieldRowHeight, "HUD X Position", hudX);
        hudYInput = addField(rightColumn, fieldsTop + 2 * fieldRowHeight, "HUD Y Position", hudY);

        int y = fieldsTop + 3 * fieldRowHeight + 4;
        int buttonRowHeight = 24;

        addToggle(contentLeft, y, "Show Date/Time", config.showDateTime,
                value -> config.showDateTime = value);
        addToggle(rightColumn, y, "Show Twitch", config.showTwitchFollowers,
                value -> config.showTwitchFollowers = value);
        y += buttonRowHeight;

        addToggle(contentLeft, y, "Show Weather", config.showWeather,
                value -> config.showWeather = value);
        addToggle(rightColumn, y, "Show RSS Feed", config.showRSSFeed,
                value -> config.showRSSFeed = value);
        y += buttonRowHeight;

        addToggle(contentLeft, y, "12 Hour Format", config.use12HourFormat,
                value -> config.use12HourFormat = value);
        this.addRenderableWidget(Button.builder(
                Component.literal("Alignment: " + alignmentName(config.alignment)),
                button -> {
                    ModConfig.ConfigData.HudAlignment[] values =
                            ModConfig.ConfigData.HudAlignment.values();
                    int next = ((config.alignment == null ? 0 : config.alignment.ordinal()) + 1)
                            % values.length;
                    config.alignment = values[next];
                    // Centered columns/rows use hudX/hudY as offsets, edges as margins.
                    hudXInput.setValue(String.valueOf(next % 3 == 1 ? 0 : 10));
                    hudYInput.setValue(String.valueOf(next / 3 == 1 ? 0 : 10));
                    button.setMessage(Component.literal("Alignment: " + alignmentName(config.alignment)));
                }
        ).bounds(rightColumn, y, columnWidth, 20).build());
        y += buttonRowHeight + 6;

        this.addRenderableWidget(Button.builder(
                Component.literal("Save"),
                button -> saveSettings()
        ).bounds(this.width / 2 - 105, y, 100, 20).build());

        this.addRenderableWidget(Button.builder(
                Component.literal("Done"),
                button -> this.onClose()
        ).bounds(this.width / 2 + 5, y, 100, 20).build());
    }

    private EditBox addField(int x, int y, String label, String value) {
        EditBox input = new EditBox(this.font, x, y + 11, columnWidth, 20, Component.literal(label));
        input.setValue(value == null ? "" : value);
        this.addRenderableWidget(input);
        return input;
    }

    private interface ToggleSetter {
        void set(boolean value);
    }

    private void addToggle(int x, int y, String label, boolean initial, ToggleSetter setter) {
        boolean[] state = {initial};
        this.addRenderableWidget(Button.builder(
                Component.literal(label + ": " + (state[0] ? "ON" : "OFF")),
                button -> {
                    state[0] = !state[0];
                    setter.set(state[0]);
                    button.setMessage(Component.literal(label + ": " + (state[0] ? "ON" : "OFF")));
                }
        ).bounds(x, y, columnWidth, 20).build());
    }

    private static String valueOr(EditBox input, String fallback) {
        return input == null ? fallback : input.getValue();
    }

    private static String alignmentName(ModConfig.ConfigData.HudAlignment alignment) {
        if (alignment == null) {
            return "Top Left";
        }
        String[] parts = alignment.name().toLowerCase().split("_");
        StringBuilder name = new StringBuilder();
        for (String part : parts) {
            if (!name.isEmpty()) {
                name.append(' ');
            }
            name.append(Character.toUpperCase(part.charAt(0))).append(part.substring(1));
        }
        return name.toString();
    }

    private void saveSettings() {
        if (twitchChannelInput == null) {
            return;
        }
        ModConfig.ConfigData config = ModConfig.get();
        config.twitchChannelName = twitchChannelInput.getValue().trim();
        config.twitchClientId = twitchClientIdInput.getValue().trim();
        config.twitchOAuthToken = twitchTokenInput.getValue().trim();
        config.rssFeedUrl = rssFeedUrlInput.getValue().trim();
        try {
            // Parse both values before assigning either, so an invalid
            // value cannot leave a half-updated position behind.
            int newHudX = Integer.parseInt(hudXInput.getValue().trim());
            int newHudY = Integer.parseInt(hudYInput.getValue().trim());
            config.hudX = newHudX;
            config.hudY = newHudY;
        } catch (NumberFormatException e) {
            // Keep old values
        }
        ModConfig.save();
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta) {
        this.extractBackground(graphics, mouseX, mouseY, delta);
        graphics.centeredText(this.font, this.title, this.width / 2, 10, 0xFFFFFFFF);
        int rightColumn = contentLeft + columnWidth + 8;
        int fieldRowHeight = 34;
        graphics.text(this.font, "Twitch Channel", contentLeft, fieldsTop, 0xFFFFFFFF, true);
        graphics.text(this.font, "Twitch Client ID", contentLeft, fieldsTop + fieldRowHeight, 0xFFFFFFFF, true);
        graphics.text(this.font, "OAuth Token", contentLeft, fieldsTop + 2 * fieldRowHeight, 0xFFFFFFFF, true);
        graphics.text(this.font, "RSS Feed URL", rightColumn, fieldsTop, 0xFFFFFFFF, true);
        graphics.text(this.font, "HUD X Position", rightColumn, fieldsTop + fieldRowHeight, 0xFFFFFFFF, true);
        graphics.text(this.font, "HUD Y Position", rightColumn, fieldsTop + 2 * fieldRowHeight, 0xFFFFFFFF, true);
        super.extractRenderState(graphics, mouseX, mouseY, delta);
    }

    @Override
    public boolean shouldCloseOnEsc() {
        return true;
    }

    @Override
    public void onClose() {
        saveSettings();
        this.minecraft.gui.setScreen(this.parent);
    }

    @Override
    public void removed() {
        // Also persist when the screen is replaced without going through onClose().
        saveSettings();
        super.removed();
    }
}
