package nl.hu.s3.alertbot.common.application;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import nl.hu.s3.alertbot.audit.data.AuditLogRepository;
import nl.hu.s3.alertbot.audit.domain.AuditLog;
import nl.hu.s3.alertbot.common.BaseUnitTest;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import java.util.UUID;
import nl.hu.s3.alertbot.moderation.domain.SeverityLevel;

@DisplayName("AuditService")
class AuditServiceTest extends BaseUnitTest {

    @Mock
    private AuditLogRepository repository;

    @InjectMocks
    private AuditService service;

    @Captor
    private ArgumentCaptor<AuditLog> logCaptor;

    private final UUID actorId = UUID.randomUUID();
    private final UUID entityId = UUID.randomUUID();

    @Nested
    @DisplayName("log")
    class Log {

        @Test
        @DisplayName("saves audit log entry")
        void savesEntry() {
            service.log(actorId, "TEST_ACTION", "USER", entityId, "test details");

            verify(repository).save(logCaptor.capture());
            var saved = logCaptor.getValue();
            assertEquals(actorId, saved.getActorId());
            assertEquals("TEST_ACTION", saved.getAction());
            assertEquals("USER", saved.getEntityType());
            assertEquals(entityId, saved.getEntityId());
            assertEquals("test details", saved.getDetails());
        }
    }

    @Nested
    @DisplayName("logDetection")
    class LogDetection {

        @Test
        @DisplayName("logs profanity detection")
        void logsProfane() {
            service.logDetection(actorId, entityId, "bad word", 0.9, true);

            verify(repository).save(logCaptor.capture());
            var saved = logCaptor.getValue();
            assertEquals("PROFANITY_DETECTED", saved.getAction());
            assertTrue(saved.getDetails().contains("profane=true"));
        }

        @Test
        @DisplayName("logs clean content")
        void logsClean() {
            service.logDetection(actorId, entityId, "hello", 0.0, false);

            verify(repository).save(logCaptor.capture());
            var saved = logCaptor.getValue();
            assertEquals("CONTENT_CLEAN", saved.getAction());
            assertTrue(saved.getDetails().contains("profane=false"));
        }
    }

    @Nested
    @DisplayName("logModeration")
    class LogModeration {

        @Test
        @DisplayName("logs moderation action")
        void logsAction() {
            service.logModeration(actorId, entityId, "WARN", SeverityLevel.HIGH, "profanity");

            verify(repository).save(logCaptor.capture());
            var saved = logCaptor.getValue();
            assertEquals("MODERATION_WARN", saved.getAction());
            assertTrue(saved.getDetails().contains("severity=HIGH"));
            assertTrue(saved.getDetails().contains("reason=\"profanity\""));
        }
    }
}
