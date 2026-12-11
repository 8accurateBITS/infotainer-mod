package com.infotainer;

import com.infotainer.config.InfotainerConfigScreen;
import com.infotainer.config.ModConfig;
import com.infotainer.mixin.HudRenderMixin;
import com.infotainer.util.TwitchApiClient;
import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.client.KeyMapping;
import net.minecraft.resources.Identifier;
import org.lwjgl.glfw.GLFW;

public class Infotainer implements ClientModInitializer {
    public static final String MOD_ID = "infotainer";
    public static final String MOD_NAME = "Infotainer";

    private static final KeyMapping.Category CATEGORY = KeyMapping.Category.register(
            Identifier.fromNamespaceAndPath(MOD_ID, "controls"));

    private static final KeyMapping SETTINGS_KEY = new KeyMapping(
            "key.infotainer.settings",
            InputConstants.Type.KEYSYM,
            GLFW.GLFW_KEY_I,
            CATEGORY);

    @Override
    public void onInitializeClient() {
        ModConfig.load();
        TwitchApiClient.initialize();

        KeyMappingHelper.registerKeyMapping(SETTINGS_KEY);

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            boolean pressed = false;
            while (SETTINGS_KEY.consumeClick()) {
                pressed = true;
            }
            if (pressed && !(client.gui.screen() instanceof InfotainerConfigScreen)) {
                client.gui.setScreen(new InfotainerConfigScreen(client.gui.screen()));
            }
        });

        HudElementRegistry.addLast(
                Identifier.fromNamespaceAndPath(MOD_ID, "hud"),
                HudRenderMixin::render);
    }

    public static KeyMapping getSettingsKeyBinding() {
        return SETTINGS_KEY;
    }
}
