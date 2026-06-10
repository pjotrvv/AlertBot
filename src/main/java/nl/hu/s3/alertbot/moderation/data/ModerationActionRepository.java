package nl.hu.s3.alertbot.moderation.data;

import nl.hu.s3.alertbot.moderation.domain.ActionType;
import nl.hu.s3.alertbot.moderation.domain.ModerationAction;
import org.springframework.data.jpa.repository.JpaRepository;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

public interface ModerationActionRepository extends JpaRepository<ModerationAction, UUID> {
    List<ModerationAction> findByGuildIdAndAcknowledgedFalse(UUID guildId);
    List<ModerationAction> findByTargetUserId(UUID targetUserId);
    long countByTargetUserIdAndGuildIdAndActionTypeAndCreatedAtAfter(
        UUID targetUserId, UUID guildId, ActionType actionType, Instant after);
    void deleteByTargetUserId(UUID targetUserId);
}
