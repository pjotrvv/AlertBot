package nl.hu.s3.alertbot.common.application;

import java.util.UUID;

public final class DiscordUtils {

    private DiscordUtils() {}

    public static UUID toUuid(String snowflake) {
        return UUID.nameUUIDFromBytes(snowflake.getBytes());
    }

    public static long parseSnowflake(String snowflake) {
        try {
            return Long.parseLong(snowflake);
        } catch (NumberFormatException e) {
            return 0L;
        }
    }
}
