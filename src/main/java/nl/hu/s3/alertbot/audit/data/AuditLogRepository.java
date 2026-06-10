package nl.hu.s3.alertbot.audit.data;

import nl.hu.s3.alertbot.audit.domain.AuditLog;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.UUID;

public interface AuditLogRepository extends JpaRepository<AuditLog, UUID> {
    java.util.List<AuditLog> findByActorId(java.util.UUID actorId);
    void deleteByActorId(java.util.UUID actorId);
}
