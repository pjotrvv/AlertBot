package nl.hu.s3.alertbot.audit.domain;

import jakarta.persistence.Entity;
import java.time.Instant;
import java.util.UUID;
import nl.hu.s3.alertbot.common.domain.BaseEntity;

@Entity
public class AuditLog extends BaseEntity {

    private UUID actorId;
    private String action;
    private String entityType;
    private UUID entityId;
    private String details;

    protected AuditLog() {}

    public AuditLog(UUID actorId, String action, String entityType, UUID entityId, String details) {
        this.actorId = actorId;
        this.action = action;
        this.entityType = entityType;
        this.entityId = entityId;
        this.details = details;
    }

    public UUID getActorId() { return actorId; }
    public String getAction() { return action; }
    public String getEntityType() { return entityType; }
    public UUID getEntityId() { return entityId; }
    public String getDetails() { return details; }
}
