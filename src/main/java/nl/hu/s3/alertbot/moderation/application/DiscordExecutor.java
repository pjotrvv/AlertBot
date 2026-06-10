package nl.hu.s3.alertbot.moderation.application;

import java.time.Duration;
import java.util.concurrent.CompletableFuture;

public interface DiscordExecutor {
    boolean isAvailable();
    CompletableFuture<Void> warn(long guildId, long userId, String reason, String content);
    CompletableFuture<Void> mute(long guildId, long userId, Duration duration, String reason, String content);
    CompletableFuture<Void> kick(long guildId, long userId, String reason, String content);
    CompletableFuture<Void> ban(long guildId, long userId, String reason, String content);
    CompletableFuture<Void> deleteMessage(long guildId, long channelId, long messageId, String reason);
}
