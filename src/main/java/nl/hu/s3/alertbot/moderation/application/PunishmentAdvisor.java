package nl.hu.s3.alertbot.moderation.application;

import nl.hu.s3.alertbot.detection.domain.DetectionResult;
import nl.hu.s3.alertbot.moderation.domain.ActionType;
import nl.hu.s3.alertbot.moderation.domain.ModerationAction;
import java.time.Duration;
import java.util.List;
import java.util.concurrent.CompletableFuture;

public interface PunishmentAdvisor {

    CompletableFuture<PunishmentRecommendation> recommend(
        DetectionResult detection,
        String content,
        List<ModerationAction> recentInfractions,
        long totalWarningCount);

    record PunishmentRecommendation(ActionType action, Duration duration, String reason) {}
}
