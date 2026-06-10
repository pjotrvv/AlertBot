package nl.hu.s3.alertbot.common.application;

import nl.hu.s3.alertbot.audit.data.AuditLogRepository;
import nl.hu.s3.alertbot.audit.domain.AuditLog;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;
import nl.hu.s3.alertbot.moderation.domain.SeverityLevel;

@Service
@Transactional
public class AuditService {

    private static final Logger log = LoggerFactory.getLogger(AuditService.class);

    private final AuditLogRepository repository;

    public AuditService(AuditLogRepository repository) {
        this.repository = repository;
    }

    public void log(UUID actorId, String action, String entityType, UUID entityId, String details) {
        var entry = new AuditLog(actorId, action, entityType, entityId, details);
        repository.save(entry);
        log.info("AUDIT: actor={} action={} type={} entity={} details=\"{}\"",
            actorId, action, entityType, entityId, details);
    }

    public void logDetection(UUID actorId, UUID guildId, String content, double score, boolean profane) {
        var details = "content=\"%s\" score=%.2f profane=%s"
            .formatted(truncate(content, 100), score, profane);
        log(actorId, profane ? "PROFANITY_DETECTED" : "CONTENT_CLEAN",
            "PROFANITY_CHECK", guildId, details);
    }

    public void logModeration(UUID actorId, UUID guildId, String actionType, SeverityLevel severity, String reason) {
        var details = "action=%s severity=%s reason=\"%s\""
            .formatted(actionType, severity, reason);
        log(actorId, "MODERATION_" + actionType, "USER", guildId, details);
    }

    private static String truncate(String s, int max) {
        if (s == null) return "";
        return s.length() <= max ? s : s.substring(0, max) + "...";
    }
}
