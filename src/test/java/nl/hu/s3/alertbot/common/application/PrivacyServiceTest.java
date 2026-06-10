package nl.hu.s3.alertbot.common.application;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import nl.hu.s3.alertbot.audit.data.AuditLogRepository;
import nl.hu.s3.alertbot.audit.domain.AuditLog;
import nl.hu.s3.alertbot.common.BaseUnitTest;
import nl.hu.s3.alertbot.detection.data.ProfanityCheckRepository;
import nl.hu.s3.alertbot.detection.domain.ContentType;
import nl.hu.s3.alertbot.detection.domain.DetectionResult;
import nl.hu.s3.alertbot.detection.domain.ProfanityCheck;
import nl.hu.s3.alertbot.moderation.data.ModerationActionRepository;
import nl.hu.s3.alertbot.moderation.domain.ActionType;
import nl.hu.s3.alertbot.moderation.domain.ModerationAction;
import nl.hu.s3.alertbot.moderation.domain.SeverityLevel;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.mockito.Mock;
import java.util.List;
import java.util.UUID;

@DisplayName("PrivacyService")
class PrivacyServiceTest extends BaseUnitTest {

    @Mock
    private ProfanityCheckRepository profanityCheckRepository;
    @Mock
    private ModerationActionRepository moderationActionRepository;
    @Mock
    private AuditLogRepository auditLogRepository;

    private PrivacyService service;
    private final UUID targetUserId = UUID.randomUUID();

    @BeforeEach
    void setUp() {
        service = new PrivacyService(profanityCheckRepository,
            moderationActionRepository, auditLogRepository);
    }

    @Nested
    @DisplayName("exportData")
    class ExportData {

        @Test
        @DisplayName("returns report with all records for user")
        void returnsReport() {
            var check = new ProfanityCheck(targetUserId, UUID.randomUUID(), "test", ContentType.MESSAGE);
            check.assignResult(new DetectionResult(true, 0.9, "profanity"));
            var action = new ModerationAction(targetUserId, UUID.randomUUID(), "bad", ActionType.WARN, SeverityLevel.MEDIUM);
            var log = new AuditLog(targetUserId, "TEST", "USER", targetUserId, "details");

            when(profanityCheckRepository.findByTargetUserId(targetUserId)).thenReturn(List.of(check));
            when(moderationActionRepository.findByTargetUserId(targetUserId)).thenReturn(List.of(action));
            when(auditLogRepository.findByActorId(targetUserId)).thenReturn(List.of(log));

            var report = service.exportData(targetUserId);

            assertEquals(1, report.checks().size());
            assertEquals(1, report.actions().size());
            assertEquals(1, report.logs().size());
            assertEquals(3, report.totalRecords());
        }

        @Test
        @DisplayName("returns empty report when no data exists")
        void returnsEmptyReport() {
            when(profanityCheckRepository.findByTargetUserId(targetUserId)).thenReturn(List.of());
            when(moderationActionRepository.findByTargetUserId(targetUserId)).thenReturn(List.of());
            when(auditLogRepository.findByActorId(targetUserId)).thenReturn(List.of());

            var report = service.exportData(targetUserId);

            assertEquals(0, report.totalRecords());
        }
    }

    @Nested
    @DisplayName("deleteData")
    class DeleteData {

        @Test
        @DisplayName("deletes all records for user")
        void deletesAll() {
            service.deleteData(targetUserId);

            verify(profanityCheckRepository).deleteByTargetUserId(targetUserId);
            verify(moderationActionRepository).deleteByTargetUserId(targetUserId);
            verify(auditLogRepository).deleteByActorId(targetUserId);
        }
    }
}
