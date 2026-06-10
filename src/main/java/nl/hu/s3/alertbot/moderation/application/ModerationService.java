package nl.hu.s3.alertbot.moderation.application;

import nl.hu.s3.alertbot.moderation.domain.ActionType;
import nl.hu.s3.alertbot.moderation.domain.ModerationAction;
import nl.hu.s3.alertbot.moderation.domain.SeverityLevel;
import nl.hu.s3.alertbot.moderation.data.ModerationActionRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Service
@Transactional
public class ModerationService {

    private final ModerationActionRepository repository;

    public ModerationService(ModerationActionRepository repository) {
        this.repository = repository;
    }

    public ModerationAction takeAction(UUID targetUserId, UUID guildId, String reason,
                                       ActionType actionType, SeverityLevel severity) {
        var action = new ModerationAction(targetUserId, guildId, reason, actionType, severity);
        return repository.save(action);
    }

    public void acknowledgeAction(UUID actionId) {
        var action = repository.findById(actionId)
            .orElseThrow(() -> new IllegalArgumentException("Action not found: " + actionId));
        action.acknowledge();
        repository.save(action);
    }

    @Transactional(readOnly = true)
    public List<ModerationAction> getPendingActions(UUID guildId) {
        return repository.findByGuildIdAndAcknowledgedFalse(guildId);
    }

    @Transactional(readOnly = true)
    public List<ModerationAction> getActionsForUser(UUID targetUserId) {
        return repository.findByTargetUserId(targetUserId);
    }

    @Transactional(readOnly = true)
    public long countWarningsSince(UUID targetUserId, UUID guildId, Duration window) {
        var since = Instant.now().minus(window);
        return repository.countByTargetUserIdAndGuildIdAndActionTypeAndCreatedAtAfter(
            targetUserId, guildId, ActionType.WARN, since);
    }
}
