package lk.syntaurix.classkit.util;

import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;

public final class TimeUtil {

    public static final ZoneId COLOMBO = ZoneId.of("Asia/Colombo");
    private static final DateTimeFormatter DISPLAY_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    private TimeUtil() {
    }

    public static String formatColombo(Instant instant) {
        if (instant == null) {
            return null;
        }
        return instant.atZone(COLOMBO).format(DISPLAY_FORMATTER);
    }
}
