package nl.hu.s3.alertbot.moderation.domain;

import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import java.time.Instant;
import java.util.UUID;
import nl.hu.s3.alertbot.common.domain.BaseEntity;

@Entity
public class ModerationAction extends BaseEntity {

    private UUID targetUserId;
    private UUID guildId;
    private String reason;

    @Enumerated(EnumType.STRING)
    private ActionType actionType;

    @Enumerated(EnumType.STRING)
    private SeverityLevel severity;

    private boolean acknowledged;
    private Instant acknowledgedAt;

    protected ModerationAction() {}

    public ModerationAction(UUID targetUserId, UUID guildId, String reason,
                            ActionType actionType, SeverityLevel severity) {
        this.targetUserId = targetUserId;
        this.guildId = guildId;
        this.reason = reason;
        this.actionType = actionType;
        this.severity = severity;
        this.acknowledged = false;
    }

    public void acknowledge() {
        this.acknowledged = true;
        this.acknowledgedAt = Instant.now();
        markUpdated();
    }

    public UUID getTargetUserId() { return targetUserId; }
    public UUID getGuildId() { return guildId; }
    public String getReason() { return reason; }
    public ActionType getActionType() { return actionType; }
    public SeverityLevel getSeverity() { return severity; }
    public boolean isAcknowledged() { return acknowledged; }
    public Instant getAcknowledgedAt() { return acknowledgedAt; }
}
