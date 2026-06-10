package nl.hu.s3.alertbot.moderation.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import java.util.UUID;
import nl.hu.s3.alertbot.common.domain.BaseEntity;

@Entity
public class AllowlistEntry extends BaseEntity {

    private UUID guildId;

    @Column(nullable = false)
    private String word;

    protected AllowlistEntry() {}

    public AllowlistEntry(UUID guildId, String word) {
        this.guildId = guildId;
        this.word = word.toLowerCase().trim();
    }

    public UUID getGuildId() { return guildId; }
    public String getWord() { return word; }
}
