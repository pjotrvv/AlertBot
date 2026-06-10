package nl.hu.s3.alertbot.common.application;

import nl.hu.s3.alertbot.audit.data.AuditLogRepository;
import nl.hu.s3.alertbot.audit.domain.AuditLog;
import nl.hu.s3.alertbot.detection.data.ProfanityCheckRepository;
import nl.hu.s3.alertbot.detection.domain.ProfanityCheck;
import nl.hu.s3.alertbot.moderation.data.ModerationActionRepository;
import nl.hu.s3.alertbot.moderation.domain.ModerationAction;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.List;
import java.util.UUID;

@Service
@Transactional(readOnly = true)
public class PrivacyService {

    private final ProfanityCheckRepository profanityCheckRepository;
    private final ModerationActionRepository moderationActionRepository;
    private final AuditLogRepository auditLogRepository;

    public PrivacyService(ProfanityCheckRepository profanityCheckRepository,
                          ModerationActionRepository moderationActionRepository,
                          AuditLogRepository auditLogRepository) {
        this.profanityCheckRepository = profanityCheckRepository;
        this.moderationActionRepository = moderationActionRepository;
        this.auditLogRepository = auditLogRepository;
    }

    @Transactional(readOnly = true)
    public PrivacyReport exportData(UUID targetUserId) {
        var checks = profanityCheckRepository.findByTargetUserId(targetUserId);
        var actions = moderationActionRepository.findByTargetUserId(targetUserId);
        var logs = auditLogRepository.findByActorId(targetUserId);
        return new PrivacyReport(targetUserId, checks, actions, logs);
    }

    @Transactional
    public void deleteData(UUID targetUserId) {
        profanityCheckRepository.deleteByTargetUserId(targetUserId);
        moderationActionRepository.deleteByTargetUserId(targetUserId);
        auditLogRepository.deleteByActorId(targetUserId);
    }

    public record PrivacyReport(
        UUID targetUserId,
        List<ProfanityCheck> checks,
        List<ModerationAction> actions,
        List<AuditLog> logs
    ) {
        public int totalRecords() {
            return checks.size() + actions.size() + logs.size();
        }
    }
}
