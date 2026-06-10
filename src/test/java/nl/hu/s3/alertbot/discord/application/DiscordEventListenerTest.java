package nl.hu.s3.alertbot.discord.application;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import nl.hu.s3.alertbot.common.BaseUnitTest;
import nl.hu.s3.alertbot.common.application.AuditService;
import nl.hu.s3.alertbot.detection.application.MessageBatcher;
import nl.hu.s3.alertbot.detection.domain.ContentType;
import nl.hu.s3.alertbot.detection.domain.DetectionResult;
import nl.hu.s3.alertbot.detection.domain.ProfanityCheck;
import nl.hu.s3.alertbot.moderation.application.AutoModerationService;
import nl.hu.s3.alertbot.moderation.application.ModerationService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.Mock;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

@DisplayName("DiscordEventListener")
class DiscordEventListenerTest extends BaseUnitTest {

    @Mock
    private MessageBatcher messageBatcher;

    @Mock
    private ModerationService moderationService;

    @Mock
    private AutoModerationService autoModerationService;

    @Mock
    private AuditService auditService;

    private DiscordEventListener listener;

    @BeforeEach
    void setUp() {
        lenient().when(autoModerationService.handle(anyString(), anyString(), anyString(), any(), any(), any(), any()))
            .thenReturn(CompletableFuture.completedFuture(null));
        listener = new DiscordEventListener(messageBatcher, moderationService,
            autoModerationService, auditService, List.of());
    }

    @Captor
    private ArgumentCaptor<UUID> userIdCaptor;

    @Captor
    private ArgumentCaptor<UUID> guildIdCaptor;

    @Captor
    private ArgumentCaptor<String> contentCaptor;

    @Captor
    private ArgumentCaptor<ContentType> typeCaptor;

    private final UUID userId = UUID.fromString("00000000-0000-0000-0000-000000000001");
    private final UUID guildId = UUID.fromString("00000000-0000-0000-0000-000000000002");

    @Nested
    @DisplayName("onMessage")
    class OnMessage {

        @Test
        @DisplayName("delegates to batcher with MESSAGE content type")
        void delegatesToBatcher() {
            var result = new DetectionResult(true, 0.9, "bad");
            var check = new ProfanityCheck(userId, guildId, "bad message", ContentType.MESSAGE);
            check.assignResult(result);
            when(messageBatcher.submit(any(), any(), any(), any()))
                .thenReturn(CompletableFuture.completedFuture(check));

            listener.onMessage(guildId.toString(), userId.toString(), "bad message", "111", "222");

            verify(messageBatcher).submit(userIdCaptor.capture(), guildIdCaptor.capture(),
                contentCaptor.capture(), typeCaptor.capture());
            assertEquals(ContentType.MESSAGE, typeCaptor.getValue());
            assertEquals("bad message", contentCaptor.getValue());
            verify(auditService).logDetection(any(), any(), any(), anyDouble(), eq(true));
            verify(autoModerationService).handle(anyString(), anyString(), anyString(), any(), any(), any(), any());
        }

        @Test
        @DisplayName("does not trigger auto-moderation for clean content")
        void noAutoModerationForCleanContent() {
            var result = new DetectionResult(false, 0.1, null);
            var check = new ProfanityCheck(userId, guildId, "clean message", ContentType.MESSAGE);
            check.assignResult(result);
            when(messageBatcher.submit(any(), any(), any(), any()))
                .thenReturn(CompletableFuture.completedFuture(check));

            listener.onMessage(guildId.toString(), userId.toString(), "clean message", "111", "222");

            verify(auditService).logDetection(any(), any(), any(), anyDouble(), eq(false));
            verify(autoModerationService, never()).handle(anyString(), anyString(), anyString(), any(), any(), any(), any());
        }
    }

    @Nested
    @DisplayName("onUsernameUpdate")
    class OnUsernameUpdate {

        @Test
        @DisplayName("delegates to batcher with USERNAME content type")
        void delegatesWithUsernameType() {
            var check = new ProfanityCheck(userId, guildId, "baduser", ContentType.USERNAME);
            check.assignResult(new DetectionResult(false, 0.2, null));
            when(messageBatcher.submit(any(), any(), any(), any()))
                .thenReturn(CompletableFuture.completedFuture(check));

            listener.onUsernameUpdate(guildId.toString(), userId.toString(), "baduser");

            verify(messageBatcher).submit(any(), any(), any(), typeCaptor.capture());
            assertEquals(ContentType.USERNAME, typeCaptor.getValue());
        }
    }
}
