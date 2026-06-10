package nl.hu.s3.alertbot.moderation.application;

import net.dv8tion.jda.api.JDA;
import net.dv8tion.jda.api.Permission;
import net.dv8tion.jda.api.entities.Guild;
import net.dv8tion.jda.api.entities.MessageEmbed;
import net.dv8tion.jda.api.entities.User;
import nl.hu.s3.alertbot.common.application.AlertEmbed;
import nl.hu.s3.alertbot.discord.application.LogChannelService;
import nl.hu.s3.alertbot.moderation.domain.ActionType;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;

@Component
public class DiscordModerationExecutor implements DiscordExecutor {

    private static final Logger log = LoggerFactory.getLogger(DiscordModerationExecutor.class);

    private final JDA jda;
    private final LogChannelService logChannelService;

    public DiscordModerationExecutor(Optional<JDA> jda, LogChannelService logChannelService) {
        this.jda = jda.orElse(null);
        this.logChannelService = logChannelService;
    }

    @Override
    public boolean isAvailable() {
        return jda != null;
    }

    @Override
    public CompletableFuture<Void> warn(long guildId, long userId, String reason, String content) {
        var guild = resolveGuild(guildId);
        if (guild == null) return CompletableFuture.completedFuture(null);

        var embed = AlertEmbed.warnDm(reason, content, "Further violations may lead to mute, kick, or ban.");
        return guild.retrieveMemberById(userId).submit()
            .thenCompose(member -> sendDm(member.getUser(), embed))
            .thenAccept(v -> {
                log.info("WARN user={} guild={} reason=\"{}\"", userId, guildId, reason);
                logChannelService.logEmbed(String.valueOf(guildId),
                    AlertEmbed.moderationAction(userId, guildId, ActionType.WARN, reason));
            })
            .exceptionally(ex -> {
                log.warn("Failed to warn user={} guild={}: {}", userId, guildId, ex.getMessage());
                return null;
            });
    }

    @Override
    public CompletableFuture<Void> mute(long guildId, long userId, Duration duration, String reason, String content) {
        var guild = resolveGuild(guildId);
        if (guild == null) return CompletableFuture.completedFuture(null);

        var embed = AlertEmbed.muteDm(reason, content, duration.toMinutes() + " minutes");
        return guild.retrieveMemberById(userId).submit()
            .thenCompose(member -> {
                var user = member.getUser();
                return sendDm(user, embed)
                    .thenCompose(v -> {
                        if (!guild.getSelfMember().hasPermission(Permission.MODERATE_MEMBERS)) {
                            log.warn("Missing MODERATE_MEMBERS in guild={}", guildId);
                            return CompletableFuture.completedFuture(null);
                        }
                        return member.timeoutFor(duration).reason(reason).submit();
                    });
            })
            .thenAccept(v -> {
                log.info("MUTE user={} guild={} duration={} reason=\"{}\"",
                    userId, guildId, duration.toMinutes(), reason);
                logChannelService.logEmbed(String.valueOf(guildId),
                    AlertEmbed.moderationAction(userId, guildId, ActionType.MUTE, reason));
            })
            .exceptionally(ex -> {
                log.warn("Failed to mute user={} guild={}: {}", userId, guildId, ex.getMessage());
                return null;
            });
    }

    @Override
    public CompletableFuture<Void> kick(long guildId, long userId, String reason, String content) {
        var guild = resolveGuild(guildId);
        if (guild == null) return CompletableFuture.completedFuture(null);

        var embed = AlertEmbed.kickDm(reason, content);
        return guild.retrieveMemberById(userId).submit()
            .thenCompose(member -> {
                var user = member.getUser();
                return sendDm(user, embed)
                    .exceptionally(ex -> {
                        log.warn("Failed to DM before kick user={}: {}", userId, ex.getMessage());
                        return null;
                    })
                    .thenCompose(v -> {
                        if (!guild.getSelfMember().hasPermission(Permission.KICK_MEMBERS)) {
                            log.warn("Missing KICK_MEMBERS in guild={}", guildId);
                            return CompletableFuture.completedFuture(null);
                        }
                        return guild.kick(member).reason(reason).submit();
                    });
            })
            .thenAccept(v -> {
                log.info("KICK user={} guild={} reason=\"{}\"", userId, guildId, reason);
                logChannelService.logEmbed(String.valueOf(guildId),
                    AlertEmbed.moderationAction(userId, guildId, ActionType.KICK, reason));
            })
            .exceptionally(ex -> {
                log.warn("Failed to kick user={} guild={}: {}", userId, guildId, ex.getMessage());
                return null;
            });
    }

    @Override
    public CompletableFuture<Void> ban(long guildId, long userId, String reason, String content) {
        var guild = resolveGuild(guildId);
        if (guild == null) return CompletableFuture.completedFuture(null);

        var embed = AlertEmbed.banDm(reason, content);
        return guild.retrieveMemberById(userId).submit()
            .thenCompose(member -> {
                var user = member.getUser();
                return sendDm(user, embed)
                    .exceptionally(ex -> {
                        log.warn("Failed to DM before ban user={}: {}", userId, ex.getMessage());
                        return null;
                    })
                    .thenCompose(v -> {
                        if (!guild.getSelfMember().hasPermission(Permission.BAN_MEMBERS)) {
                            log.warn("Missing BAN_MEMBERS in guild={}", guildId);
                            return CompletableFuture.completedFuture(null);
                        }
                        return guild.ban(member, 1, java.util.concurrent.TimeUnit.DAYS)
                            .reason(reason).submit();
                    });
            })
            .thenAccept(v -> {
                log.info("BAN user={} guild={} reason=\"{}\"", userId, guildId, reason);
                logChannelService.logEmbed(String.valueOf(guildId),
                    AlertEmbed.moderationAction(userId, guildId, ActionType.BAN, reason));
            })
            .exceptionally(ex -> {
                log.warn("Failed to ban user={} guild={}: {}", userId, guildId, ex.getMessage());
                return null;
            });
    }

    @Override
    public CompletableFuture<Void> deleteMessage(long guildId, long channelId, long messageId, String reason) {
        var guild = resolveGuild(guildId);
        if (guild == null) return CompletableFuture.completedFuture(null);

        var channel = guild.getTextChannelById(channelId);
        if (channel == null) {
            log.warn("Channel not found for delete: guild={} channel={}", guildId, channelId);
            return CompletableFuture.completedFuture(null);
        }

        return channel.deleteMessageById(messageId)
            .reason(reason)
            .submit()
            .thenAccept(v -> log.info("DELETED message guild={} channel={} msg={}", guildId, channelId, messageId))
            .exceptionally(ex -> {
                log.warn("Failed to delete message guild={} channel={} msg={}: {}",
                    guildId, channelId, messageId, ex.getMessage());
                return null;
            });
    }

    private CompletableFuture<Void> sendDm(User user, MessageEmbed embed) {
        return user.openPrivateChannel()
            .flatMap(channel -> channel.sendMessageEmbeds(embed))
            .submit()
            .thenAccept(v -> log.debug("DM sent to user={}: {}", user.getId(), embed.getTitle()))
            .exceptionally(ex -> {
                log.warn("Failed to DM user={}: {}", user.getId(), ex.getMessage());
                return null;
            });
    }

    private Guild resolveGuild(long guildId) {
        if (jda == null) return null;
        var guild = jda.getGuildById(guildId);
        if (guild == null) {
            log.warn("Guild not found: {}", guildId);
        }
        return guild;
    }

}
