package nl.hu.s3.alertbot.feedback.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import java.util.UUID;
import nl.hu.s3.alertbot.common.domain.BaseEntity;

@Entity
public class Feedback extends BaseEntity {

    private UUID userId;
    private UUID guildId;

    @Column(nullable = false, length = 2000)
    private String message;

    protected Feedback() {}

    public Feedback(UUID userId, UUID guildId, String message) {
        this.userId = userId;
        this.guildId = guildId;
        this.message = message;
    }

    public UUID getUserId() { return userId; }
    public UUID getGuildId() { return guildId; }
    public String getMessage() { return message; }
}
