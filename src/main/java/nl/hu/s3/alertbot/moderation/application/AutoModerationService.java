package nl.hu.s3.alertbot.moderation.application;

import nl.hu.s3.alertbot.common.application.AuditService;
import nl.hu.s3.alertbot.common.application.DiscordUtils;
import nl.hu.s3.alertbot.detection.domain.ContentType;
import nl.hu.s3.alertbot.detection.domain.DetectionResult;
import nl.hu.s3.alertbot.moderation.domain.ActionType;
import nl.hu.s3.alertbot.moderation.domain.ModerationAction;
import nl.hu.s3.alertbot.moderation.domain.SeverityLevel;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.util.Comparator;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.stream.Collectors;

@Service
@Transactional
public class AutoModerationService {

    private static final Logger log = LoggerFactory.getLogger(AutoModerationService.class);

    private final DiscordExecutor executor;
    private final ModerationService moderationService;
    private final AuditService auditService;
    private final AllowlistService allowlistService;
    private final ModerationConfig config;
    private final QuietModeService quietModeService;
    private final PunishmentAdvisor punishmentAdvisor;

    public AutoModerationService(DiscordExecutor executor,
                                  ModerationService moderationService,
                                  AuditService auditService,
                                  AllowlistService allowlistService,
                                  ModerationConfig config,
                                  QuietModeService quietModeService,
                                  PunishmentAdvisor punishmentAdvisor) {
        this.executor = executor;
        this.moderationService = moderationService;
        this.auditService = auditService;
        this.allowlistService = allowlistService;
        this.config = config;
        this.quietModeService = quietModeService;
        this.punishmentAdvisor = punishmentAdvisor;
    }

    public CompletableFuture<Void> handle(String userIdSnowflake, String guildIdSnowflake,
                                           String content, ContentType contentType, DetectionResult detection,
                                           String channelId, String messageId) {
        if (detection == null || !detection.isProfane()) return CompletableFuture.completedFuture(null);

        var userId = DiscordUtils.toUuid(userIdSnowflake);
        var guildId = DiscordUtils.toUuid(guildIdSnowflake);

        if (allowlistService.containsAny(guildId, content)) {
            log.info("Allowlist match, skipping auto-moderation for guild={}", guildIdSnowflake);
            return CompletableFuture.completedFuture(null);
        }

        var allActions = moderationService.getActionsForUser(userId);
        var recentInfos = filterRecent(allActions);
        var totalWarnings = countWarnings(allActions);

        return punishmentAdvisor.recommend(detection, content, recentInfos, totalWarnings)
            .thenAccept(recommendation -> {
                moderationService.takeAction(userId, guildId, recommendation.reason(),
                    recommendation.action(), toSeverity(recommendation.action()));
                auditService.logModeration(userId, guildId, recommendation.action().name(),
                    toSeverity(recommendation.action()), recommendation.reason());

                log.warn("AUTO_MOD: user={} guild={} action={} reason=\"{}\"",
                    userIdSnowflake, guildIdSnowflake, recommendation.action(), recommendation.reason());

                if (!executor.isAvailable()) {
                    log.warn("JDA not available, skipping Discord action execution");
                    return;
                }
                if (quietModeService.isQuiet(guildIdSnowflake)) {
                    log.info("Quiet mode active for guild={}, skipping", guildIdSnowflake);
                    return;
                }

                if (channelId != null && messageId != null) {
                    executor.deleteMessage(
                        DiscordUtils.parseSnowflake(guildIdSnowflake),
                        DiscordUtils.parseSnowflake(channelId),
                        DiscordUtils.parseSnowflake(messageId),
                        recommendation.reason()
                    );
                }

                executeDiscordAction(DiscordUtils.parseSnowflake(guildIdSnowflake), DiscordUtils.parseSnowflake(userIdSnowflake),
                    recommendation, content);
            });
    }

    private void executeDiscordAction(long guildId, long userId,
                                      PunishmentAdvisor.PunishmentRecommendation rec, String content) {
        var action = rec.action();
        var reason = rec.reason();

        switch (action) {
            case WARN -> executor.warn(guildId, userId, reason, content);
            case MUTE -> executor.mute(guildId, userId, rec.duration(), reason, content);
            case KICK -> executor.kick(guildId, userId, reason, content);
            case BAN -> executor.ban(guildId, userId, reason, content);
            case FLAG_FOR_REVIEW -> log.info("FLAGGED user={} guild={} reason=\"{}\"", userId, guildId, reason);
        }
    }

    private static List<ModerationAction> filterRecent(List<ModerationAction> actions) {
        var thirtyDays = java.time.Instant.now().minus(java.time.Duration.ofDays(30));
        return actions.stream()
            .filter(a -> a.getCreatedAt().isAfter(thirtyDays))
            .sorted(Comparator.comparing(ModerationAction::getCreatedAt).reversed())
            .limit(20)
            .collect(Collectors.toList());
    }

    private static long countWarnings(List<ModerationAction> actions) {
        return actions.stream().filter(a -> a.getActionType() == ActionType.WARN).count();
    }

    private static SeverityLevel toSeverity(ActionType action) {
        return switch (action) {
            case WARN -> SeverityLevel.LOW;
            case MUTE -> SeverityLevel.MEDIUM;
            case KICK -> SeverityLevel.HIGH;
            case BAN -> SeverityLevel.CRITICAL;
            case FLAG_FOR_REVIEW -> SeverityLevel.LOW;
        };
    }

    private static String buildReason(DetectionResult result) {
        var phrase = result.getDetectedPhrase();
        var labels = result.getLabelScores();
        if (labels != null && !labels.isEmpty()) {
            var topLabel = labels.entrySet().stream()
                .max(java.util.Map.Entry.comparingByValue())
                .map(e -> e.getKey() + "=" + String.format("%.2f", e.getValue()))
                .orElse("");
            return phrase != null ? phrase + " (" + topLabel + ")" : "profanity detected (" + topLabel + ")";
        }
        return phrase != null ? phrase : "profanity detected";
    }

    public SeverityLevel determineSeverity(double score) {
        if (score >= config.getBanThreshold()) return SeverityLevel.CRITICAL;
        if (score >= config.getKickThreshold()) return SeverityLevel.HIGH;
        if (score >= config.getMuteThreshold()) return SeverityLevel.MEDIUM;
        if (score >= config.getWarnThreshold()) return SeverityLevel.LOW;
        return SeverityLevel.LOW;
    }
}
