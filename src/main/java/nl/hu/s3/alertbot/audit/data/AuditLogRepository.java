package nl.hu.s3.alertbot.audit.data;

import nl.hu.s3.alertbot.audit.domain.AuditLog;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.UUID;

public interface AuditLogRepository extends JpaRepository<AuditLog, UUID> {
}
