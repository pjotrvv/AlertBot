package nl.hu.s3.alertbot.detection.domain;

import static org.junit.jupiter.api.Assertions.*;
import nl.hu.s3.alertbot.common.BaseUnitTest;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import java.util.UUID;

@DisplayName("ProfanityCheck")
class ProfanityCheckTest extends BaseUnitTest {

    private final UUID userId = UUID.randomUUID();
    private final UUID guildId = UUID.randomUUID();

    @Nested
    @DisplayName("assignResult")
    class AssignResult {

        @Test
        @DisplayName("sets result on check")
        void setsResult() {
            var check = new ProfanityCheck(userId, guildId, "bad message", ContentType.MESSAGE);
            var result = new DetectionResult(true, 0.95, "bad");

            check.assignResult(result);

            assertTrue(check.hasResult());
            assertEquals(result, check.getResult());
        }
    }

    @Nested
    @DisplayName("construction")
    class Construction {

        @Test
        @DisplayName("creates check without result")
        void createsWithoutResult() {
            var check = new ProfanityCheck(userId, guildId, "hello", ContentType.MESSAGE);

            assertEquals(userId, check.getTargetUserId());
            assertEquals(guildId, check.getGuildId());
            assertEquals("hello", check.getContent());
            assertEquals(ContentType.MESSAGE, check.getContentType());
            assertFalse(check.hasResult());
        }
    }
}
