package com.infotainer.util;

import net.minecraft.client.Minecraft;

public final class WeatherUtil {
    private WeatherUtil() {
    }

    public static String getWeatherInfo() {
        Minecraft client = Minecraft.getInstance();
        if (client.level == null || !client.level.canHaveWeather()) {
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
