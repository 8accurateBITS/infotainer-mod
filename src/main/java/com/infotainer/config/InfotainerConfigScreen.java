package com.infotainer.config;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

public class InfotainerConfigScreen extends Screen {
    private final Screen parent;
    private EditBox twitchChannelInput;
    private EditBox twitchTokenInput;
    private EditBox hudXInput;
    private EditBox hudYInput;

    public InfotainerConfigScreen(Screen parent) {
        super(Component.literal("Infotainer Settings"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        super.init();
        ModConfig.ConfigData config = ModConfig.get();

        int y = 30;
        int spacing = 30;

        twitchChannelInput = new EditBox(this.font, 220, y, 150, 20, Component.literal("Twitch Channel"));
        twitchChannelInput.setValue(config.twitchChannelName);
        this.addRenderableWidget(twitchChannelInput);
        this.setInitialFocus(twitchChannelInput);

        y += spacing;

        twitchTokenInput = new EditBox(this.font, 220, y, 150, 20, Component.literal("OAuth Token"));
        twitchTokenInput.setValue(config.twitchOAuthToken);
        twitchTokenInput.setMaxLength(512);
        this.addRenderableWidget(twitchTokenInput);

        y += spacing;

        hudXInput = new EditBox(this.font, 220, y, 150, 20, Component.literal("X Position"));
        hudXInput.setValue(String.valueOf(config.hudX));
        this.addRenderableWidget(hudXInput);

        y += spacing;

        hudYInput = new EditBox(this.font, 220, y, 150, 20, Component.literal("Y Position"));
        hudYInput.setValue(String.valueOf(config.hudY));
        this.addRenderableWidget(hudYInput);

        y += spacing + 10;

        this.addRenderableWidget(Button.builder(
                Component.literal(config.showDateTime ? "Show Date/Time: ON" : "Show Date/Time: OFF"),
                button -> {
                    config.showDateTime = !config.showDateTime;
                    button.setMessage(Component.literal(
                            config.showDateTime ? "Show Date/Time: ON" : "Show Date/Time: OFF"));
                }
        ).bounds(10, y, 200, 20).build());

        this.addRenderableWidget(Button.builder(
                Component.literal(config.showTwitchFollowers ? "Show Twitch: ON" : "Show Twitch: OFF"),
                button -> {
                    config.showTwitchFollowers = !config.showTwitchFollowers;
                    button.setMessage(Component.literal(
                            config.showTwitchFollowers ? "Show Twitch: ON" : "Show Twitch: OFF"));
                }
        ).bounds(220, y, 200, 20).build());

        y += spacing;

        this.addRenderableWidget(Button.builder(
                Component.literal(config.showWeather ? "Show Weather: ON" : "Show Weather: OFF"),
                button -> {
                    config.showWeather = !config.showWeather;
                    button.setMessage(Component.literal(
                            config.showWeather ? "Show Weather: ON" : "Show Weather: OFF"));
                }
        ).bounds(10, y, 200, 20).build());

        y += spacing + 20;

        this.addRenderableWidget(Button.builder(
                Component.literal("Save"),
                button -> saveSettings()
        ).bounds(this.width / 2 - 105, y, 100, 20).build());

        this.addRenderableWidget(Button.builder(
                Component.literal("Done"),
                button -> this.onClose()
        ).bounds(this.width / 2 + 5, y, 100, 20).build());
    }

    private void saveSettings() {
        ModConfig.ConfigData config = ModConfig.get();
        config.twitchChannelName = twitchChannelInput.getValue();
        config.twitchOAuthToken = twitchTokenInput.getValue();
        try {
            config.hudX = Integer.parseInt(hudXInput.getValue());
            config.hudY = Integer.parseInt(hudYInput.getValue());
        } catch (NumberFormatException e) {
            // Keep old values
        }
        ModConfig.save();
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta) {
        this.extractBackground(graphics, mouseX, mouseY, delta);
        graphics.centeredText(this.font, this.title, this.width / 2, 10, 0xFFFFFFFF);
        graphics.text(this.font, "Twitch Channel", 10, 36, 0xFFFFFFFF, true);
        graphics.text(this.font, "OAuth Token", 10, 66, 0xFFFFFFFF, true);
        graphics.text(this.font, "HUD X Position", 10, 96, 0xFFFFFFFF, true);
        graphics.text(this.font, "HUD Y Position", 10, 126, 0xFFFFFFFF, true);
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
}
