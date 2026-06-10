package nl.hu.s3.alertbot.moderation.domain;

import static org.junit.jupiter.api.Assertions.*;
import nl.hu.s3.alertbot.common.BaseUnitTest;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import java.util.UUID;

@DisplayName("ModerationAction")
class ModerationActionTest extends BaseUnitTest {

    private final UUID userId = UUID.randomUUID();
    private final UUID guildId = UUID.randomUUID();

    @Nested
    @DisplayName("acknowledge")
    class Acknowledge {

        @Test
        @DisplayName("marks action as acknowledged")
        void marksAsAcknowledged() {
            var action = new ModerationAction(userId, guildId, "profanity",
                ActionType.WARN, SeverityLevel.HIGH);
            assertFalse(action.isAcknowledged());
            assertNull(action.getAcknowledgedAt());

            action.acknowledge();

            assertTrue(action.isAcknowledged());
            assertNotNull(action.getAcknowledgedAt());
        }

        @Test
        @DisplayName("sets acknowledged timestamp")
        void setsTimestamp() {
            var action = new ModerationAction(userId, guildId, "spam",
                ActionType.BAN, SeverityLevel.CRITICAL);

            action.acknowledge();

            assertNotNull(action.getAcknowledgedAt());
        }
    }

    @Nested
    @DisplayName("construction")
    class Construction {

        @Test
        @DisplayName("creates unacknowledged action with given values")
        void createsUnacknowledgedAction() {
            var action = new ModerationAction(userId, guildId, "test reason",
                ActionType.MUTE, SeverityLevel.MEDIUM);

            assertEquals(userId, action.getTargetUserId());
            assertEquals(guildId, action.getGuildId());
            assertEquals("test reason", action.getReason());
            assertEquals(ActionType.MUTE, action.getActionType());
            assertEquals(SeverityLevel.MEDIUM, action.getSeverity());
            assertFalse(action.isAcknowledged());
        }
    }
}
