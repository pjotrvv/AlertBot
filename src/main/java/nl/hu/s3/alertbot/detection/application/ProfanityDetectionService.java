package nl.hu.s3.alertbot.detection.application;

import nl.hu.s3.alertbot.detection.domain.ContentType;
import nl.hu.s3.alertbot.detection.domain.DetectionResult;
import nl.hu.s3.alertbot.detection.domain.ProfanityCheck;
import nl.hu.s3.alertbot.detection.data.ProfanityCheckRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import java.util.concurrent.CompletableFuture;
import java.util.UUID;

@Service
public class ProfanityDetectionService {

    private final AIGateway aiGateway;
    private final ProfanityCheckRepository repository;
    private final TransactionTemplate txTemplate;

    public ProfanityDetectionService(AIGateway aiGateway,
                                     ProfanityCheckRepository repository,
                                     PlatformTransactionManager txManager) {
        this.aiGateway = aiGateway;
        this.repository = repository;
        this.txTemplate = new TransactionTemplate(txManager);
    }

    public CompletableFuture<ProfanityCheck> analyze(UUID targetUserId, UUID guildId,
                                                     String content, ContentType contentType) {
        return aiGateway.analyze(content)
            .thenApply(result -> txTemplate.execute(status -> {
                var check = new ProfanityCheck(targetUserId, guildId, content, contentType);
                check.assignResult(result);
                return repository.save(check);
            }));
    }

    public CompletableFuture<Boolean> isProfane(String content, double threshold) {
        return aiGateway.analyze(content)
            .thenApply(result -> result.exceedsThreshold(threshold));
    }
}
