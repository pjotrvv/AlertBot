package nl.hu.s3.alertbot.common.application;

import net.dv8tion.jda.api.EmbedBuilder;
import net.dv8tion.jda.api.entities.MessageEmbed;
import nl.hu.s3.alertbot.moderation.domain.ActionType;
import nl.hu.s3.alertbot.moderation.domain.ModerationAction;
import java.awt.Color;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.List;

public final class AlertEmbed {

    private static final Color BLURPLE = new Color(0x5865F2);
    private static final Color WARN    = new Color(0xFEE75C);
    private static final Color MUTE    = new Color(0xFAA61A);
    private static final Color KICK    = new Color(0xED4245);
    private static final Color BAN     = new Color(0xED4245);
    private static final Color SUCCESS = new Color(0x57F287);
    private static final Color ERROR   = new Color(0xED4245);
    private static final Color INFO    = BLURPLE;

    private static final DateTimeFormatter FMT = DateTimeFormatter.RFC_1123_DATE_TIME
        .withZone(ZoneId.systemDefault());

    private AlertEmbed() {}

    public static MessageEmbed moderationAction(long userId, long guildId, ActionType action, String reason) {
        return new EmbedBuilder()
            .setColor(colorForAction(action))
            .setTitle(emojiForAction(action) + " " + labelForAction(action))
            .setDescription("A moderation action has been taken.")
            .addField("User", "<@%d> (`%d`)".formatted(userId, userId), true)
            .addField("Action", "`%s`".formatted(action.name()), true)
            .addField("Reason", reason, false)
            .setTimestamp(Instant.now())
            .setFooter("AlertBot Moderation", null)
            .build();
    }

    public static MessageEmbed warnDm(String reason, String content, String footer) {
        var eb = new EmbedBuilder()
            .setColor(WARN)
            .setTitle("⚠️ Warning")
            .setDescription("You have received a warning.")
            .addField("Reason", reason, false)
            .addField("Server", "AlertBot Moderation", true);
        if (content != null && !content.isBlank()) {
            eb.addField("Detected Content", "```" + truncate(content, 200) + "```", false);
        }
        return eb
            .addField("Note", footer, false)
            .setTimestamp(Instant.now())
            .setFooter("AlertBot Moderation", null)
            .build();
    }

    public static MessageEmbed muteDm(String reason, String content, String duration) {
        var eb = new EmbedBuilder()
            .setColor(MUTE)
            .setTitle("🔇 Timeout / Mute")
            .setDescription("You have been timed out.")
            .addField("Reason", reason, false)
            .addField("Duration", duration, true);
        if (content != null && !content.isBlank()) {
            eb.addField("Detected Content", "```" + truncate(content, 200) + "```", false);
        }
        eb.setTimestamp(Instant.now())
            .setFooter("AlertBot Moderation", null);
        return eb.build();
    }

    public static MessageEmbed kickDm(String reason, String content) {
        var eb = new EmbedBuilder()
            .setColor(KICK)
            .setTitle("👢 Kick")
            .setDescription("You have been removed from the server.")
            .addField("Reason", reason, false);
        if (content != null && !content.isBlank()) {
            eb.addField("Detected Content", "```" + truncate(content, 200) + "```", false);
        }
        eb.addField("Note", "You have been removed from the server.", false)
            .setTimestamp(Instant.now())
            .setFooter("AlertBot Moderation", null);
        return eb.build();
    }

    public static MessageEmbed banDm(String reason, String content) {
        var eb = new EmbedBuilder()
            .setColor(BAN)
            .setTitle("🚫 Ban")
            .setDescription("You have been banned from the server.")
            .addField("Reason", reason, false);
        if (content != null && !content.isBlank()) {
            eb.addField("Detected Content", "```" + truncate(content, 200) + "```", false);
        }
        eb.addField("Note", "This ban is permanent. Contact server moderators to appeal.", false)
            .setTimestamp(Instant.now())
            .setFooter("AlertBot Moderation", null);
        return eb.build();
    }

    public static MessageEmbed status(boolean quietActive, long remainingMinutes, long ping, int memberCount) {
        var eb = new EmbedBuilder()
            .setColor(INFO)
            .setTitle("AlertBot Status")
            .addField("Monitoring", "✅ Active", true)
            .addField("Gateway Ping", "`%d ms`".formatted(ping), true)
            .addField("Members", "`%d`".formatted(memberCount), true);
        if (quietActive) {
            eb.addField("Quiet Mode", "🔇 Active (%d min remaining)".formatted(remainingMinutes), false);
        } else {
            eb.addField("Quiet Mode", "Off", false);
        }
        eb.setTimestamp(Instant.now())
            .setFooter("AlertBot", null);
        return eb.build();
    }

    public static MessageEmbed warnCommand(String userMention, String reason, String actionId) {
        return new EmbedBuilder()
            .setColor(WARN)
            .setTitle("⚠️ Warning Issued")
            .setDescription("User %s has been warned.".formatted(userMention))
            .addField("Reason", reason, false)
            .addField("Action ID", "`%s`".formatted(actionId), false)
            .setTimestamp(Instant.now())
            .setFooter("AlertBot", null)
            .build();
    }

    public static MessageEmbed quietCommand(int minutes) {
        return new EmbedBuilder()
            .setColor(MUTE)
            .setTitle("🔇 Quiet Mode Enabled")
            .setDescription("Auto-moderation suppressed for `%d` minutes.".formatted(minutes))
            .setTimestamp(Instant.now())
            .setFooter("AlertBot", null)
            .build();
    }

    public static MessageEmbed infractions(String userMention, List<ModerationAction> actions) {
        var eb = new EmbedBuilder()
            .setColor(INFO)
            .setTitle("Infractions for " + userMention)
            .setDescription("Total: **%d** actions".formatted(actions.size()));

        var limit = Math.min(actions.size(), 15);
        for (int i = 0; i < limit; i++) {
            var a = actions.get(i);
            var date = FMT.format(a.getCreatedAt());
            eb.addField(
                "%s %s — %s".formatted(
                    emojiForAction(a.getActionType()),
                    a.getActionType().name(),
                    a.getSeverity().name()),
                "\"" + truncate(a.getReason(), 80) + "\"\n" + date,
                false);
        }
        if (actions.size() > 15) {
            eb.addField("", "... and %d more".formatted(actions.size() - 15), false);
        }
        eb.setTimestamp(Instant.now())
            .setFooter("AlertBot", null);
        return eb.build();
    }

    public static MessageEmbed error(String message) {
        return new EmbedBuilder()
            .setColor(ERROR)
            .setTitle("Error")
            .setDescription(message)
            .setTimestamp(Instant.now())
            .setFooter("AlertBot", null)
            .build();
    }

    public static MessageEmbed success(String message) {
        return new EmbedBuilder()
            .setColor(SUCCESS)
            .setTitle("Success")
            .setDescription(message)
            .setTimestamp(Instant.now())
            .setFooter("AlertBot", null)
            .build();
    }

    public static MessageEmbed permissionError(String permission) {
        return new EmbedBuilder()
            .setColor(ERROR)
            .setTitle("Permission Denied")
            .setDescription("You need `%s` to perform this action.".formatted(permission))
            .setTimestamp(Instant.now())
            .setFooter("AlertBot", null)
            .build();
    }

    public static String truncate(String s, int max) {
        if (s == null) return "";
        return s.length() <= max ? s : s.substring(0, max) + "...";
    }

    private static Color colorForAction(ActionType action) {
        return switch (action) {
            case WARN -> WARN;
            case MUTE -> MUTE;
            case KICK -> KICK;
            case BAN -> BAN;
            case FLAG_FOR_REVIEW -> INFO;
        };
    }

    private static String emojiForAction(ActionType action) {
        return switch (action) {
            case WARN -> "⚠️";
            case MUTE -> "🔇";
            case KICK -> "👢";
            case BAN -> "🚫";
            case FLAG_FOR_REVIEW -> "🏴";
        };
    }

    private static String labelForAction(ActionType action) {
        return switch (action) {
            case WARN -> "Warning";
            case MUTE -> "Timeout / Mute";
            case KICK -> "Kick";
            case BAN -> "Ban";
            case FLAG_FOR_REVIEW -> "Flagged for Review";
        };
    }
}
