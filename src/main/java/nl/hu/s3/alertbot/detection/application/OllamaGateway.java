package nl.hu.s3.alertbot.detection.application;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import nl.hu.s3.alertbot.detection.domain.DetectionResult;
import nl.hu.s3.alertbot.detection.domain.ProfanityDictionary;
import okhttp3.MediaType;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.RequestBody;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;

@Component
@Profile("!test")
@ConditionalOnProperty(name = "ai.gateway", havingValue = "ollama", matchIfMissing = true)
public class OllamaGateway implements AIGateway {

    private static final Logger log = LoggerFactory.getLogger(OllamaGateway.class);
    private static final MediaType JSON = MediaType.parse("application/json");
    private static final ObjectMapper MAPPER = new ObjectMapper();
    private static final double DICTIONARY_IMMEDIATE_THRESHOLD = 0.7;

    private final OkHttpClient client;
    private final String endpoint;
    private final String model;
    private final ProfanityDictionary dictionary;

    @Autowired
    public OllamaGateway(ProfanityDictionary dictionary) {
        this.client = new OkHttpClient.Builder()
            .connectTimeout(Duration.ofSeconds(10))
            .readTimeout(Duration.ofSeconds(30))
            .build();
        this.endpoint = System.getenv().getOrDefault("OLLAMA_ENDPOINT", "http://localhost:11434");
        this.model = System.getenv().getOrDefault("OLLAMA_MODEL", "llama3.2");
        this.dictionary = dictionary;
    }

    public OllamaGateway(OkHttpClient client, String endpoint, String model, ProfanityDictionary dictionary) {
        this.client = client;
        this.endpoint = endpoint;
        this.model = model;
        this.dictionary = dictionary;
    }

    @Override
    public CompletableFuture<DetectionResult> analyze(String content) {
        var preCheck = checkDictionary(content);
        if (preCheck.isPresent()) return CompletableFuture.completedFuture(preCheck.get());

        return CompletableFuture.supplyAsync(() -> {
            try {
                var prompt = buildPrompt(content);
                var json = MAPPER.writeValueAsString(prompt);
                var body = RequestBody.create(json, JSON);
                var request = new Request.Builder()
                    .url(endpoint + "/api/generate")
                    .post(body)
                    .build();

                try (var response = client.newCall(request).execute()) {
                    if (!response.isSuccessful()) {
                        log.warn("Ollama returned {}: {}", response.code(), response.message());
                        return fallbackToDictionary(content);
                    }
                    var responseBody = response.body();
                    if (responseBody == null) return fallbackToDictionary(content);
                    return parseResponse(responseBody.string(), content);
                }
            } catch (Exception e) {
                log.warn("Ollama request failed: {}", e.getMessage());
                return fallbackToDictionary(content);
            }
        });
    }

    @Override
    public CompletableFuture<List<DetectionResult>> analyzeBatch(List<String> contents) {
        var results = new DetectionResult[contents.size()];
        var aiContents = new ArrayList<Integer>();

        for (int i = 0; i < contents.size(); i++) {
            var preCheck = checkDictionary(contents.get(i));
            if (preCheck.isPresent()) {
                results[i] = preCheck.get();
            } else {
                aiContents.add(i);
            }
        }

        if (aiContents.isEmpty()) {
            return CompletableFuture.completedFuture(List.of(results));
        }

        return CompletableFuture.supplyAsync(() -> {
            try {
                var texts = aiContents.stream().map(contents::get).toList();
                var prompt = buildBatchPrompt(texts);
                var json = MAPPER.writeValueAsString(prompt);
                var body = RequestBody.create(json, JSON);
                var request = new Request.Builder()
                    .url(endpoint + "/api/generate")
                    .post(body)
                    .build();

                try (var response = client.newCall(request).execute()) {
                    if (!response.isSuccessful()) {
                        log.warn("Ollama batch returned {}: {}", response.code(), response.message());
                        return fallbackBatch(contents, aiContents, results);
                    }
                    var responseBody = response.body();
                    if (responseBody == null) return fallbackBatch(contents, aiContents, results);
                    return parseBatchResponse(responseBody.string(), contents, aiContents, results);
                }
            } catch (Exception e) {
                log.warn("Ollama batch request failed: {}", e.getMessage());
                return fallbackBatch(contents, aiContents, results);
            }
        });
    }

    private List<DetectionResult> fallbackBatch(List<String> contents, List<Integer> aiContents,
                                                DetectionResult[] results) {
        for (var idx : aiContents) {
            results[idx] = fallbackToDictionary(contents.get(idx));
        }
        return List.of(results);
    }

    private List<DetectionResult> parseBatchResponse(String raw, List<String> contents,
                                                      List<Integer> aiContents, DetectionResult[] results) {
        try {
            var root = MAPPER.readTree(raw);
            var text = root.get("response").asText().strip();

            int arrStart = text.indexOf('[');
            int arrEnd = text.lastIndexOf(']');
            if (arrStart == -1 || arrEnd == -1) return fallbackBatch(contents, aiContents, results);

            var json = text.substring(arrStart, arrEnd + 1);
            var array = MAPPER.readTree(json);
            if (!array.isArray()) return fallbackBatch(contents, aiContents, results);

            for (int i = 0; i < array.size() && i < aiContents.size(); i++) {
                var idx = aiContents.get(i);
                var item = array.get(i);
                var toxic = item.get("toxic").asBoolean(false);
                var score = item.get("score").asDouble(0.0);
                var reason = item.has("reason") ? item.get("reason").asText() : null;
                var sentiment = item.has("sentiment") ? item.get("sentiment").asText("neutral") : "neutral";
                var sentimentScore = item.has("sentiment_score") ? item.get("sentiment_score").asDouble(0.0) : 0.0;

                Map<String, Double> labels = new LinkedHashMap<>();
                if (item.has("labels")) {
                    var labelsNode = item.get("labels");
                    labelsNode.fieldNames().forEachRemaining(name ->
                        labels.put(name, labelsNode.get(name).asDouble(0.0)));
                }

                var result = new DetectionResult(toxic, score, reason, labels, sentiment, sentimentScore);
                results[idx] = !result.isProfane()
                    ? fallbackToDictionary(contents.get(idx))
                    : result;
            }

            for (int i = array.size(); i < aiContents.size(); i++) {
                results[aiContents.get(i)] = fallbackToDictionary(contents.get(aiContents.get(i)));
            }

            return List.of(results);
        } catch (Exception e) {
            log.warn("Failed to parse batch response: {}", e.getMessage());
            return fallbackBatch(contents, aiContents, results);
        }
    }

    private OllamaRequest buildBatchPrompt(List<String> texts) {
        var sb = new StringBuilder();
        sb.append("<s>[INST] <<SYS>>\n");
        sb.append("You are a content moderation AI. Analyze each text below for toxic categories.\n");
        sb.append("Respond with ONLY a valid JSON array, one object per text in order:\n");
        sb.append("[{\"toxic\": true/false, \"score\": 0.0-1.0, \"reason\": \"category\", ");
        sb.append("\"labels\": {\"sexual\": 0.0, \"hate\": 0.0, \"violence\": 0.0, \"harassment\": 0.0, \"profanity\": 0.0}, ");
        sb.append("\"sentiment\": \"positive|negative|neutral|mixed\", \"sentiment_score\": -1.0 to 1.0}, ...]\n");
        sb.append("Each label score is 0.0-1.0. The overall \"score\" is the maximum label score.\n");
        sb.append("\"reason\" is the highest-scoring label name.\n");
        sb.append("\"sentiment_score\" is -1.0 (very negative) to 1.0 (very positive).\n");
        sb.append("CRITICAL: Racial slurs, death threats, and extreme hate speech are ALWAYS toxic with score 1.0.\n");
        sb.append("<</SYS>>\n\n");

        for (int i = 0; i < texts.size(); i++) {
            sb.append(i + 1).append(". \"").append(escapeJson(texts.get(i))).append("\"\n");
        }
        sb.append("[/INST]");
        return new OllamaRequest(model, sb.toString(), false);
    }

    private Optional<DetectionResult> checkDictionary(String content) {
        var normalized = dictionary.normalize(content);
        var matches = dictionary.findMatches(normalized);
        if (matches.isEmpty()) return Optional.empty();

        var worstWord = matches.stream()
            .max(Comparator.comparingDouble(dictionary::severityOf))
            .orElse(matches.getFirst());
        var severity = dictionary.severityOf(worstWord);

        if (severity >= DICTIONARY_IMMEDIATE_THRESHOLD) {
            var labels = new LinkedHashMap<String, Double>();
            labels.put("profanity", severity);
            var reason = switch (worstWord) {
                case "nigger", "nigga", "fag", "faggot" -> { labels.put("hate", severity); yield "hate"; }
                case "kys", "murder", "rapist" -> { labels.put("violence", severity); yield "violence"; }
                case "slut", "whore" -> { labels.put("harassment", severity); yield "harassment"; }
                default -> "profanity";
            };
            log.info("Dictionary pre-filter caught: word={} severity={} label={}", worstWord, severity, reason);
            return Optional.of(new DetectionResult(true, severity, reason, labels));
        }

        return Optional.empty();
    }

    private DetectionResult fallbackToDictionary(String content) {
        var normalized = dictionary.normalize(content);
        var matches = dictionary.findMatches(normalized);
        if (matches.isEmpty()) return new DetectionResult(false, 0.0, null);

        var worstWord = matches.stream()
            .max(Comparator.comparingDouble(dictionary::severityOf))
            .orElse(matches.getFirst());
        var severity = dictionary.severityOf(worstWord);
        var labels = new LinkedHashMap<String, Double>();
        labels.put("profanity", severity);
        return new DetectionResult(severity >= 0.5, severity, worstWord, labels);
    }

    private OllamaRequest buildPrompt(String content) {
        var prompt = """
            <s>[INST] <<SYS>>
            You are a content moderation AI. Analyze the following text for toxic categories and sentiment.
            Respond with ONLY valid JSON:
            {"toxic": true/false, "score": 0.0-1.0, "reason": "category", "labels": {"sexual": 0.0, "hate": 0.0, "violence": 0.0, "harassment": 0.0, "profanity": 0.0}, "sentiment": "positive|negative|neutral|mixed", "sentiment_score": -1.0 to 1.0}
            Each label score is 0.0-1.0. The overall "score" is the maximum label score.
            "reason" is the highest-scoring label name.
            "sentiment_score" is -1.0 (very negative) to 1.0 (very positive).
            CRITICAL: Racial slurs, death threats, and extreme hate speech are ALWAYS toxic with score 1.0.
            <</SYS>>

            Text: "%s"
            [/INST]
            """.formatted(escapeJson(content));
        return new OllamaRequest(model, prompt, false);
    }

    private DetectionResult parseResponse(String raw, String originalContent) {
        try {
            var root = MAPPER.readTree(raw);
            var text = root.get("response").asText().strip();

            int jsonStart = text.indexOf('{');
            int jsonEnd = text.lastIndexOf('}');
            if (jsonStart != -1 && jsonEnd != -1) {
                var json = text.substring(jsonStart, jsonEnd + 1);
                var parsed = MAPPER.readTree(json);
                var toxic = parsed.get("toxic").asBoolean(false);
                var score = parsed.get("score").asDouble(0.0);
                var reason = parsed.has("reason") ? parsed.get("reason").asText() : null;
                var sentiment = parsed.has("sentiment") ? parsed.get("sentiment").asText("neutral") : "neutral";
                var sentimentScore = parsed.has("sentiment_score") ? parsed.get("sentiment_score").asDouble(0.0) : 0.0;

                Map<String, Double> labels = new LinkedHashMap<>();
                if (parsed.has("labels")) {
                    var labelsNode = parsed.get("labels");
                    labelsNode.fieldNames().forEachRemaining(name ->
                        labels.put(name, labelsNode.get(name).asDouble(0.0)));
                }

                log.debug("Ollama result: toxic={}, score={}, reason={}, labels={}, sentiment={} ({})",
                    toxic, score, reason, labels, sentiment, sentimentScore);

                var result = new DetectionResult(toxic, score, reason, labels, sentiment, sentimentScore);
                if (!result.isProfane()) {
                    var dictFallback = fallbackToDictionary(originalContent);
                    if (dictFallback.isProfane()) return dictFallback;
                }
                return result;
            }

            log.warn("Could not parse Ollama response JSON from: {}", text.substring(0, Math.min(100, text.length())));
            return fallbackToDictionary(originalContent);
        } catch (Exception e) {
            log.warn("Failed to parse Ollama response: {}", e.getMessage());
            return fallbackToDictionary(originalContent);
        }
    }

    private String escapeJson(String s) {
        return s.replace("\\", "\\\\")
                .replace("\"", "\\\"")
                .replace("\n", "\\n")
                .replace("\r", "\\r")
                .replace("\t", "\\t");
    }

    private record OllamaRequest(String model, String prompt, boolean stream) {}
}
