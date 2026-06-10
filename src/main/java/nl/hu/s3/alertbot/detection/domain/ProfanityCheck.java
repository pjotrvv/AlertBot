package nl.hu.s3.alertbot.detection.domain;

import jakarta.persistence.AttributeOverride;
import jakarta.persistence.AttributeOverrides;
import jakarta.persistence.Column;
import jakarta.persistence.Embedded;
import jakarta.persistence.Entity;
import java.util.UUID;
import nl.hu.s3.alertbot.common.domain.BaseEntity;

@Entity
public class ProfanityCheck extends BaseEntity {

    private UUID targetUserId;
    private UUID guildId;
    private String content;
    private ContentType contentType;

    @Embedded
    @AttributeOverrides({
        @AttributeOverride(name = "profane", column = @Column(name = "result_profane")),
        @AttributeOverride(name = "toxicityScore", column = @Column(name = "result_toxicity_score")),
        @AttributeOverride(name = "detectedPhrase", column = @Column(name = "result_detected_phrase")),
        @AttributeOverride(name = "sentiment", column = @Column(name = "result_sentiment")),
        @AttributeOverride(name = "sentimentScore", column = @Column(name = "result_sentiment_score"))
    })
    private DetectionResult result;

    protected ProfanityCheck() {}

    public ProfanityCheck(UUID targetUserId, UUID guildId, String content, ContentType contentType) {
        this.targetUserId = targetUserId;
        this.guildId = guildId;
        this.content = content;
        this.contentType = contentType;
    }

    public void assignResult(DetectionResult result) {
        this.result = result;
        markUpdated();
    }

    public UUID getTargetUserId() { return targetUserId; }
    public UUID getGuildId() { return guildId; }
    public String getContent() { return content; }
    public ContentType getContentType() { return contentType; }
    public DetectionResult getResult() { return result; }

    public boolean hasResult() {
        return result != null;
    }
}
