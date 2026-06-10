package nl.hu.s3.alertbot.discord.application;

import net.dv8tion.jda.api.events.guild.member.GuildMemberJoinEvent;
import net.dv8tion.jda.api.events.guild.member.update.GuildMemberUpdateNicknameEvent;
import net.dv8tion.jda.api.events.interaction.command.SlashCommandInteractionEvent;
import net.dv8tion.jda.api.events.message.MessageReceivedEvent;
import net.dv8tion.jda.api.hooks.ListenerAdapter;
import nl.hu.s3.alertbot.common.application.AuditService;
import nl.hu.s3.alertbot.common.application.DiscordUtils;
import nl.hu.s3.alertbot.detection.application.MessageBatcher;
import nl.hu.s3.alertbot.detection.domain.ContentType;
import nl.hu.s3.alertbot.moderation.application.AutoModerationService;
import nl.hu.s3.alertbot.moderation.application.ModerationService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import jakarta.annotation.Nonnull;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;

@Component
public class DiscordEventListener extends ListenerAdapter {

    private static final Logger log = LoggerFactory.getLogger(DiscordEventListener.class);

    private final MessageBatcher messageBatcher;
    private final ModerationService moderationService;
    private final AutoModerationService autoModerationService;
    private final AuditService auditService;
    private final Map<String, SlashCommandHandler> slashHandlers = new HashMap<>();

    public DiscordEventListener(MessageBatcher messageBatcher,
                                ModerationService moderationService,
                                AutoModerationService autoModerationService,
                                AuditService auditService,
                                List<SlashCommandHandler> handlers) {
        this.messageBatcher = messageBatcher;
        this.moderationService = moderationService;
        this.autoModerationService = autoModerationService;
        this.auditService = auditService;
        for (var handler : handlers) {
            slashHandlers.put(handler.getSubcommandName(), handler);
        }
    }

    @Override
    public void onMessageReceived(@Nonnull MessageReceivedEvent event) {
        if (event.getAuthor().isBot()) return;
        var userId = event.getAuthor().getId();
        var guildId = event.getGuild().getId();
        var message = event.getMessage();
        var content = message.getContentRaw();
        var channelId = message.getChannel().getId();
        var messageId = message.getId();
        log.info("MESSAGE guild={} user={} len={}", guildId, userId, content.length());
        onMessage(guildId, userId, content, channelId, messageId);
    }

    @Override
    public void onGuildMemberJoin(@Nonnull GuildMemberJoinEvent event) {
        var user = event.getUser();
        var guildId = event.getGuild().getId();
        var username = user.getName();
        log.info("JOIN guild={} user={} username=\"{}\"", guildId, user.getId(), username);
        analyze(user.getId(), guildId, username, ContentType.USERNAME, null, null);
    }

    @Override
    public void onGuildMemberUpdateNickname(@Nonnull GuildMemberUpdateNicknameEvent event) {
        var nickname = event.getNewNickname();
        if (nickname != null) {
            var userId = event.getUser().getId();
            var guildId = event.getGuild().getId();
            log.info("NICKNAME guild={} user={} new=\"{}\"", guildId, userId, nickname);
            onUsernameUpdate(guildId, userId, nickname);
        }
    }

    @Override
    public void onSlashCommandInteraction(@Nonnull SlashCommandInteractionEvent event) {
        if (!"alert".equals(event.getName())) return;
        var subcommand = event.getSubcommandName();
        if (subcommand == null) return;
        var handler = slashHandlers.get(subcommand);
        if (handler == null) {
            event.reply("Unknown subcommand: `" + subcommand + "`").setEphemeral(true).queue();
            return;
        }
        handler.handle(event);
    }

    public void onMessage(String guildId, String userId, String content,
                          String channelId, String messageId) {
        log.debug("Message from {} in guild {}", userId, guildId);
        analyze(userId, guildId, content, ContentType.MESSAGE, channelId, messageId);
    }

    public void onUsernameUpdate(String guildId, String userId, String username) {
        log.debug("Nickname update for user {} in guild {}", userId, guildId);
        analyze(userId, guildId, username, ContentType.USERNAME, null, null);
    }

    private void analyze(String userId, String guildId, String content, ContentType type,
                         String channelId, String messageId) {
        messageBatcher.submit(
            DiscordUtils.toUuid(userId),
            DiscordUtils.toUuid(guildId),
            content,
            type
        ).thenCompose(check -> {
            var result = check.getResult();
            if (result == null) return CompletableFuture.completedFuture(null);
            auditService.logDetection(DiscordUtils.toUuid(userId), DiscordUtils.toUuid(guildId), content,
                result.getToxicityScore(), result.isProfane());
            if (result.isProfane()) {
                log.warn("PROFANE type={} user={} guild={} score={} phrase=\"{}\"",
                    type, userId, guildId, result.getToxicityScore(), result.getDetectedPhrase());
                return autoModerationService.handle(userId, guildId, content, type, result,
                    channelId, messageId);
            }
            log.info("CLEAN type={} user={} guild={} score={}",
                type, userId, guildId, result.getToxicityScore());
            return CompletableFuture.completedFuture(null);
        }).exceptionally(ex -> {
            log.error("DETECTION_FAILED user={} guild={}: {}", userId, guildId, ex.getMessage());
            return null;
        });
    }
}
