package com.infotainer.util;

import net.minecraft.client.Minecraft;

public class WeatherUtil {
    public static String getWeatherInfo() {
        Minecraft client = Minecraft.getInstance();
        if (client.level == null) {
            return "No weather";
        }

        if (client.level.isThundering()) {
            return "Thunderstorm";
        } else if (client.level.isRaining()) {
            return "Raining";
        } else {
            return "Clear";
        }
    }
}
