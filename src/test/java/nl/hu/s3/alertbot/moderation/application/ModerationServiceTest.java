package nl.hu.s3.alertbot.moderation.application;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import nl.hu.s3.alertbot.common.BaseUnitTest;
import nl.hu.s3.alertbot.moderation.domain.ActionType;
import nl.hu.s3.alertbot.moderation.domain.ModerationAction;
import nl.hu.s3.alertbot.moderation.domain.SeverityLevel;
import nl.hu.s3.alertbot.moderation.data.ModerationActionRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@DisplayName("ModerationService")
class ModerationServiceTest extends BaseUnitTest {

    @Mock
    private ModerationActionRepository repository;

    @InjectMocks
    private ModerationService service;

    private final UUID userId = UUID.randomUUID();
    private final UUID guildId = UUID.randomUUID();

    @Nested
    @DisplayName("takeAction")
    class TakeAction {

        @Test
        @DisplayName("creates and saves moderation action")
        void createsAndSaves() {
            var saved = new ModerationAction(userId, guildId, "profanity",
                ActionType.WARN, SeverityLevel.HIGH);
            when(repository.save(any())).thenReturn(saved);

            var action = service.takeAction(userId, guildId, "profanity",
                ActionType.WARN, SeverityLevel.HIGH);

            assertEquals(ActionType.WARN, action.getActionType());
            assertFalse(action.isAcknowledged());
            verify(repository).save(any());
        }
    }

    @Nested
    @DisplayName("acknowledgeAction")
    class AcknowledgeAction {

        @Test
        @DisplayName("marks existing action as acknowledged")
        void marksAsAcknowledged() {
            var action = new ModerationAction(userId, guildId, "spam",
                ActionType.BAN, SeverityLevel.CRITICAL);
            when(repository.findById(action.getId())).thenReturn(Optional.of(action));
            when(repository.save(action)).thenReturn(action);

            service.acknowledgeAction(action.getId());

            assertTrue(action.isAcknowledged());
            assertNotNull(action.getAcknowledgedAt());
            verify(repository).save(action);
        }

        @Test
        @DisplayName("throws when action not found")
        void throwsWhenNotFound() {
            var id = UUID.randomUUID();
            when(repository.findById(id)).thenReturn(Optional.empty());

            assertThrows(IllegalArgumentException.class,
                () -> service.acknowledgeAction(id));
        }
    }

    @Nested
    @DisplayName("getPendingActions")
    class GetPendingActions {

        @Test
        @DisplayName("returns unacknowledged actions for guild")
        void returnsUnacknowledged() {
            var action = new ModerationAction(userId, guildId, "test",
                ActionType.FLAG_FOR_REVIEW, SeverityLevel.LOW);
            when(repository.findByGuildIdAndAcknowledgedFalse(guildId))
                .thenReturn(List.of(action));

            var result = service.getPendingActions(guildId);

            assertEquals(1, result.size());
            assertFalse(result.getFirst().isAcknowledged());
        }
    }
}
