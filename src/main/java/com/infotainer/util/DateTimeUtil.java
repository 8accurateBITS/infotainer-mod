package com.infotainer.util;

import com.infotainer.config.ModConfig;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

public final class DateTimeUtil {
    private static final DateTimeFormatter FORMAT_24H =
            DateTimeFormatter.ofPattern("uuuu-MM-dd HH:mm:ss", Locale.getDefault());
    private static final DateTimeFormatter FORMAT_12H =
            DateTimeFormatter.ofPattern("uuuu-MM-dd hh:mm:ss a", Locale.getDefault());

    private DateTimeUtil() {
    }

    public static String getCurrentDateTime() {
        DateTimeFormatter formatter = ModConfig.get().use12HourFormat ? FORMAT_12H : FORMAT_24H;
        return LocalDateTime.now().format(formatter);
    }
}
