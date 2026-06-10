package nl.hu.s3.alertbot.moderation.application;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import nl.hu.s3.alertbot.common.BaseUnitTest;
import nl.hu.s3.alertbot.common.application.AuditService;
import nl.hu.s3.alertbot.detection.domain.ContentType;
import nl.hu.s3.alertbot.detection.domain.DetectionResult;
import nl.hu.s3.alertbot.moderation.domain.ActionType;
import nl.hu.s3.alertbot.moderation.domain.ModerationAction;
import nl.hu.s3.alertbot.moderation.domain.SeverityLevel;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.mockito.Mock;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

import nl.hu.s3.alertbot.moderation.application.PunishmentAdvisor.PunishmentRecommendation;

@DisplayName("AutoModerationService")
class AutoModerationServiceTest extends BaseUnitTest {

    private static final String USER_SNOWFLAKE = "123456789";
    private static final String GUILD_SNOWFLAKE = "987654321";
    private static final long USER_ID_LONG = 123456789L;
    private static final long GUILD_ID_LONG = 987654321L;

    @Mock
    private DiscordExecutor executor;

    @Mock
    private ModerationService moderationService;

    @Mock
    private AuditService auditService;

    @Mock
    private AllowlistService allowlistService;

    @Mock
    private QuietModeService quietModeService;

    @Mock
    private PunishmentAdvisor punishmentAdvisor;

    private AutoModerationService service;

    @BeforeEach
    void setUp() {
        var config = new ModerationConfig();
        lenient().when(executor.isAvailable()).thenReturn(true);
        lenient().when(quietModeService.isQuiet(anyString())).thenReturn(false);
        lenient().when(moderationService.getActionsForUser(any())).thenReturn(List.of());
        lenient().when(moderationService.takeAction(any(), any(), anyString(), any(), any()))
            .thenReturn(mock(ModerationAction.class));
        lenient().when(punishmentAdvisor.recommend(any(), anyString(), anyList(), anyLong()))
            .thenReturn(CompletableFuture.completedFuture(
                new PunishmentRecommendation(ActionType.WARN, Duration.ZERO, "profanity detected")));
        lenient().when(executor.warn(anyLong(), anyLong(), anyString(), anyString()))
            .thenReturn(CompletableFuture.completedFuture(null));
        lenient().when(executor.mute(anyLong(), anyLong(), any(), anyString(), anyString()))
            .thenReturn(CompletableFuture.completedFuture(null));
        lenient().when(executor.kick(anyLong(), anyLong(), anyString(), anyString()))
            .thenReturn(CompletableFuture.completedFuture(null));
        lenient().when(executor.ban(anyLong(), anyLong(), anyString(), anyString()))
            .thenReturn(CompletableFuture.completedFuture(null));
        lenient().when(executor.deleteMessage(anyLong(), anyLong(), anyLong(), anyString()))
            .thenReturn(CompletableFuture.completedFuture(null));

        lenient().when(allowlistService.containsAny(any(), anyString())).thenReturn(false);
        service = new AutoModerationService(executor, moderationService, auditService, allowlistService, config, quietModeService, punishmentAdvisor);
    }

    private static UUID toUuid(String snowflake) {
        return UUID.nameUUIDFromBytes(snowflake.getBytes());
    }

    @Nested
    @DisplayName("handle with clean content")
    class HandleClean {

        @Test
        @DisplayName("does nothing when result is null")
        void doesNothingForNullResult() {
            service.handle(USER_SNOWFLAKE, GUILD_SNOWFLAKE, "hello", ContentType.MESSAGE, null, null, null);

            verify(moderationService, never()).takeAction(any(), any(), any(), any(), any());
        }

        @Test
        @DisplayName("does nothing when content is not profane")
        void doesNothingForCleanContent() {
            var result = new DetectionResult(false, 0.1, null);
            service.handle(USER_SNOWFLAKE, GUILD_SNOWFLAKE, "hello", ContentType.MESSAGE, result, null, null);

            verify(moderationService, never()).takeAction(any(), any(), any(), any(), any());
        }
    }

    @Nested
    @DisplayName("handle with profane content")
    class HandleProfane {

        @Test
        @DisplayName("takes the AI-recommended action")
        void takesRecommendedAction() {
            var result = new DetectionResult(true, 0.40, "mild", Map.of("profanity", 0.40));

            service.handle(USER_SNOWFLAKE, GUILD_SNOWFLAKE, "bad", ContentType.MESSAGE, result, null, null);

            verify(punishmentAdvisor).recommend(any(), anyString(), anyList(), anyLong());
            verify(moderationService).takeAction(
                eq(toUuid(USER_SNOWFLAKE)), eq(toUuid(GUILD_SNOWFLAKE)),
                anyString(), eq(ActionType.WARN), eq(SeverityLevel.LOW));
        }

        @Test
        @DisplayName("uses recommended action when AI suggests MUTE")
        void usesMuteRecommendation() {
            when(punishmentAdvisor.recommend(any(), anyString(), anyList(), anyLong()))
                .thenReturn(CompletableFuture.completedFuture(
                    new PunishmentRecommendation(ActionType.MUTE, Duration.ofHours(1), "harassment")));
            var result = new DetectionResult(true, 0.72, "bad", Map.of("harassment", 0.72));

            service.handle(USER_SNOWFLAKE, GUILD_SNOWFLAKE, "bad", ContentType.MESSAGE, result, null, null);

            verify(moderationService).takeAction(
                any(), any(), anyString(), eq(ActionType.MUTE), eq(SeverityLevel.MEDIUM));
            verify(executor).mute(anyLong(), anyLong(), any(), anyString(), anyString());
        }

        @Test
        @DisplayName("uses recommended action when AI suggests BAN")
        void usesBanRecommendation() {
            when(punishmentAdvisor.recommend(any(), anyString(), anyList(), anyLong()))
                .thenReturn(CompletableFuture.completedFuture(
                    new PunishmentRecommendation(ActionType.BAN, Duration.ZERO, "violence")));
            var result = new DetectionResult(true, 0.90, "violent", Map.of("violence", 0.90));

            service.handle(USER_SNOWFLAKE, GUILD_SNOWFLAKE, "bad", ContentType.MESSAGE, result, null, null);

            verify(moderationService).takeAction(
                any(), any(), anyString(), eq(ActionType.BAN), eq(SeverityLevel.CRITICAL));
            verify(executor).ban(anyLong(), anyLong(), anyString(), anyString());
        }

        @Test
        @DisplayName("uses recommended action when AI suggests KICK")
        void usesKickRecommendation() {
            when(punishmentAdvisor.recommend(any(), anyString(), anyList(), anyLong()))
                .thenReturn(CompletableFuture.completedFuture(
                    new PunishmentRecommendation(ActionType.KICK, Duration.ZERO, "hate speech")));
            var result = new DetectionResult(true, 0.82, "hateful", Map.of("hate", 0.82));

            service.handle(USER_SNOWFLAKE, GUILD_SNOWFLAKE, "bad", ContentType.MESSAGE, result, null, null);

            verify(moderationService).takeAction(
                any(), any(), anyString(), eq(ActionType.KICK), eq(SeverityLevel.HIGH));
            verify(executor).kick(anyLong(), anyLong(), anyString(), anyString());
        }

        @Test
        @DisplayName("skips Discord execution when executor unavailable")
        void skipsWhenExecutorUnavailable() {
            when(executor.isAvailable()).thenReturn(false);
            var result = new DetectionResult(true, 0.50, "bad", Map.of("profanity", 0.50));

            service.handle(USER_SNOWFLAKE, GUILD_SNOWFLAKE, "bad", ContentType.MESSAGE, result, null, null);

            verify(executor, never()).warn(anyLong(), anyLong(), anyString(), anyString());
        }

        @Test
        @DisplayName("skips Discord execution when quiet mode is active")
        void skipsWhenQuietModeActive() {
            when(quietModeService.isQuiet(GUILD_SNOWFLAKE)).thenReturn(true);
            var result = new DetectionResult(true, 0.50, "bad", Map.of("profanity", 0.50));

            service.handle(USER_SNOWFLAKE, GUILD_SNOWFLAKE, "bad", ContentType.MESSAGE, result, null, null);

            verify(executor, never()).warn(anyLong(), anyLong(), anyString(), anyString());
        }

        @Test
        @DisplayName("passes infraction history to the advisor")
        void passesInfractionHistory() {
            var result = new DetectionResult(true, 0.50, "bad", Map.of("profanity", 0.50));

            service.handle(USER_SNOWFLAKE, GUILD_SNOWFLAKE, "bad", ContentType.MESSAGE, result, null, null);

            verify(moderationService).getActionsForUser(toUuid(USER_SNOWFLAKE));
            verify(punishmentAdvisor).recommend(any(), anyString(), anyList(), anyLong());
        }
    }

    @Nested
    @DisplayName("determineSeverity")
    class DetermineSeverity {

        @Test
        @DisplayName("returns LOW for scores below mute threshold")
        void lowForLowScores() {
            assertEquals(SeverityLevel.LOW, service.determineSeverity(0.40));
        }

        @Test
        @DisplayName("returns MEDIUM for scores between mute and kick thresholds")
        void mediumForMidScores() {
            assertEquals(SeverityLevel.MEDIUM, service.determineSeverity(0.70));
        }

        @Test
        @DisplayName("returns HIGH for scores between kick and ban thresholds")
        void highForHighScores() {
            assertEquals(SeverityLevel.HIGH, service.determineSeverity(0.82));
        }

        @Test
        @DisplayName("returns CRITICAL for scores above ban threshold")
        void criticalForMaxScores() {
            assertEquals(SeverityLevel.CRITICAL, service.determineSeverity(0.90));
        }

        @Test
        @DisplayName("returns LOW for very low scores")
        void lowForVeryLow() {
            assertEquals(SeverityLevel.LOW, service.determineSeverity(0.10));
        }
    }
}
