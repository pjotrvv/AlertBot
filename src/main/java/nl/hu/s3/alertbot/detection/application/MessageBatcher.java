package nl.hu.s3.alertbot.detection.application;

import nl.hu.s3.alertbot.detection.data.ProfanityCheckRepository;
import nl.hu.s3.alertbot.detection.domain.ContentType;
import nl.hu.s3.alertbot.detection.domain.DetectionResult;
import nl.hu.s3.alertbot.detection.domain.ProfanityCheck;
import nl.hu.s3.alertbot.moderation.application.AllowlistService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;
import jakarta.annotation.PreDestroy;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;

@Component
public class MessageBatcher {

    private static final Logger log = LoggerFactory.getLogger(MessageBatcher.class);

    private final ConcurrentLinkedQueue<BatchEntry> queue = new ConcurrentLinkedQueue<>();
    private final ExecutorService scheduler = Executors.newSingleThreadExecutor(r -> {
        var t = new Thread(r, "msg-batcher");
        t.setDaemon(true);
        return t;
    });
    private final AtomicBoolean flushScheduled = new AtomicBoolean(false);

    private final AIGateway aiGateway;
    private final ProfanityCheckRepository repository;
    private final AllowlistService allowlistService;
    private final TransactionTemplate txTemplate;
    private final long debounceMs;
    private final int maxBatchSize;

    public MessageBatcher(AIGateway aiGateway,
                          ProfanityCheckRepository repository,
                          AllowlistService allowlistService,
                          PlatformTransactionManager txManager,
                          @Value("${batcher.debounce-ms:300}") long debounceMs,
                          @Value("${batcher.max-batch-size:5}") int maxBatchSize) {
        this.aiGateway = aiGateway;
        this.repository = repository;
        this.allowlistService = allowlistService;
        this.txTemplate = new TransactionTemplate(txManager);
        this.debounceMs = debounceMs;
        this.maxBatchSize = maxBatchSize;
    }

    public CompletableFuture<ProfanityCheck> submit(UUID targetUserId, UUID guildId,
                                                     String content, ContentType contentType) {
        if (allowlistService.containsAny(guildId, content)) {
            log.debug("Allowlist match, skipping detection for guild={}", guildId);
            var pc = new ProfanityCheck(targetUserId, guildId, content, contentType);
            pc.assignResult(new DetectionResult(false, 0.0, null, Map.of()));
            return CompletableFuture.completedFuture(pc);
        }
        var future = new CompletableFuture<ProfanityCheck>();
        queue.add(new BatchEntry(targetUserId, guildId, content, contentType, future));
        tryFlush();
        return future;
    }

    private void tryFlush() {
        if (queue.size() >= maxBatchSize) {
            scheduler.execute(this::flush);
        } else if (flushScheduled.compareAndSet(false, true)) {
            scheduler.execute(() -> {
                try {
                    TimeUnit.MILLISECONDS.sleep(debounceMs);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                }
                flushScheduled.set(false);
                if (!queue.isEmpty()) flush();
            });
        }
    }

    private void flush() {
        var batch = new ArrayList<BatchEntry>();
        while (!queue.isEmpty() && batch.size() < maxBatchSize) {
            var entry = queue.poll();
            if (entry != null) batch.add(entry);
        }
        if (batch.isEmpty()) return;

        log.debug("Flushing batch of {} messages", batch.size());

        var contents = batch.stream().map(BatchEntry::content).toList();
        aiGateway.analyzeBatch(contents).thenAccept(results -> {
            for (int i = 0; i < batch.size(); i++) {
                var entry = batch.get(i);
                var result = i < results.size() ? results.get(i) : new DetectionResult(false, 0.0, null);
                try {
                    var check = txTemplate.execute(status -> {
                        var pc = new ProfanityCheck(entry.targetUserId(), entry.guildId(),
                            entry.content(), entry.contentType());
                        pc.assignResult(result);
                        return repository.save(pc);
                    });
                    if (check != null) {
                        entry.future().complete(check);
                    } else {
                        entry.future().completeExceptionally(new RuntimeException("Failed to save ProfanityCheck"));
                    }
                } catch (Exception e) {
                    log.warn("Failed to save batched ProfanityCheck: {}", e.getMessage());
                    entry.future().completeExceptionally(e);
                }
            }
        }).exceptionally(ex -> {
            log.warn("Batch AI analysis failed: {}", ex.getMessage());
            for (var entry : batch) {
                entry.future().completeExceptionally(ex);
            }
            return null;
        });
    }

    @PreDestroy
    void shutdown() {
        scheduler.shutdown();
    }

    private record BatchEntry(UUID targetUserId, UUID guildId, String content,
                              ContentType contentType, CompletableFuture<ProfanityCheck> future) {}
}
