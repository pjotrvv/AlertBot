package nl.hu.s3.alertbot.detection.application;

import nl.hu.s3.alertbot.detection.domain.DetectionResult;
import nl.hu.s3.alertbot.detection.domain.ProfanityDictionary;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.concurrent.CompletableFuture;

@Component
@Profile("fallback")
public class LocalAIGateway implements AIGateway {

    private static final Logger log = LoggerFactory.getLogger(LocalAIGateway.class);

    private final ProfanityDictionary dictionary;

    public LocalAIGateway(ProfanityDictionary dictionary) {
        this.dictionary = dictionary;
    }

    @Override
    public CompletableFuture<DetectionResult> analyze(String content) {
        if (content == null || content.isBlank()) {
            return CompletableFuture.completedFuture(new DetectionResult(false, 0.0, null, Map.of(), "neutral", 0.0));
        }

        var normalized = dictionary.normalize(content);
        var matches = dictionary.findMatches(normalized);

        if (matches.isEmpty()) {
            return CompletableFuture.completedFuture(new DetectionResult(false, 0.0, null, Map.of(), "neutral", 0.0));
        }

        var worst = matches.stream()
            .mapToDouble(dictionary::severityOf)
            .max()
            .orElse(0.0);

        var detectedPhrase = matches.stream()
            .findFirst()
            .orElse(null);

        log.debug("Local detection: content='{}' matches={} worst={}",
            content.substring(0, Math.min(content.length(), 40)), matches.size(), worst);

        var profane = worst >= 0.5;
        var sentiment = profane ? "negative" : "neutral";
        var sentimentScore = profane ? -1.0 * worst : 0.0;
        var labels = new LinkedHashMap<String, Double>();
        labels.put("profanity", worst);
        return CompletableFuture.completedFuture(
            new DetectionResult(profane, worst, detectedPhrase, labels, sentiment, sentimentScore)
        );
    }
}
