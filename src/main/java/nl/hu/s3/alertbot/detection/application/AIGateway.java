package nl.hu.s3.alertbot.detection.application;

import java.util.List;
import java.util.concurrent.CompletableFuture;
import nl.hu.s3.alertbot.detection.domain.DetectionResult;

public interface AIGateway {
    CompletableFuture<DetectionResult> analyze(String content);

    default CompletableFuture<List<DetectionResult>> analyzeBatch(List<String> contents) {
        var futures = contents.stream().map(this::analyze).toList();
        return CompletableFuture.allOf(futures.toArray(CompletableFuture[]::new))
            .thenApply(v -> futures.stream().map(CompletableFuture::join).toList());
    }
}
