package nl.hu.s3.alertbot.moderation.application;

import com.fasterxml.jackson.databind.ObjectMapper;
import nl.hu.s3.alertbot.detection.domain.DetectionResult;
import nl.hu.s3.alertbot.moderation.domain.ActionType;
import nl.hu.s3.alertbot.moderation.domain.ModerationAction;
import okhttp3.MediaType;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.RequestBody;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.concurrent.CompletableFuture;

@Component
@ConditionalOnProperty(name = "ai.punishment-advisor", havingValue = "ai", matchIfMissing = true)
public class AIPunishmentAdvisor implements PunishmentAdvisor {

    private static final Logger log = LoggerFactory.getLogger(AIPunishmentAdvisor.class);
    private static final MediaType JSON = MediaType.parse("application/json");
    private static final ObjectMapper MAPPER = new ObjectMapper();
    private static final DateTimeFormatter FMT = DateTimeFormatter.ISO_LOCAL_DATE
        .withZone(ZoneId.systemDefault());

    private final OkHttpClient client;
    private final String endpoint;
    private final String model;
    private final LabelConfig labelConfig;

    @Autowired
    public AIPunishmentAdvisor(LabelConfig labelConfig) {
        this.client = new OkHttpClient.Builder()
            .connectTimeout(Duration.ofSeconds(10))
            .readTimeout(Duration.ofSeconds(30))
            .build();
        this.endpoint = System.getenv().getOrDefault("OLLAMA_ENDPOINT", "http://localhost:11434");
        this.model = System.getenv().getOrDefault("OLLAMA_MODEL", "llama3.2");
        this.labelConfig = labelConfig;
    }

    public AIPunishmentAdvisor(OkHttpClient client, String endpoint, String model, LabelConfig labelConfig) {
        this.client = client;
        this.endpoint = endpoint;
        this.model = model;
        this.labelConfig = labelConfig;
    }

    @Override
    public CompletableFuture<PunishmentRecommendation> recommend(
            DetectionResult detection, String content,
            List<ModerationAction> recentInfractions, long totalWarningCount) {
        return CompletableFuture.supplyAsync(() -> {
            try {
                var prompt = buildPrompt(detection, content, recentInfractions, totalWarningCount);
                var json = MAPPER.writeValueAsString(new OllamaRequest(model, prompt, false));
                var body = RequestBody.create(json, JSON);
                var request = new Request.Builder()
                    .url(endpoint + "/api/generate")
                    .post(body)
                    .build();

                try (var response = client.newCall(request).execute()) {
                    if (!response.isSuccessful()) {
                        log.warn("Ollama punishment request failed: {} {}", response.code(), response.message());
                        return fallback(detection, totalWarningCount);
                    }
                    var responseBody = response.body();
                    if (responseBody == null) return fallback(detection, totalWarningCount);
                    return parseResponse(responseBody.string(), detection, totalWarningCount);
                }
            } catch (Exception e) {
                log.warn("Punishment AI request failed: {}", e.getMessage());
                return fallback(detection, totalWarningCount);
            }
        });
    }

    private String buildPrompt(DetectionResult detection, String content,
                               List<ModerationAction> infractions, long totalWarnings) {
        var sb = new StringBuilder();
        sb.append("<s>[INST] <<SYS>>\n");
        sb.append("You are a moderation AI. Based on the current violation and history, recommend a punishment.\n");
        sb.append("Respond with ONLY valid JSON: {\"action\": \"WARN|MUTE|KICK|BAN\", \"reason\": \"brief explanation\"}\n");
        sb.append("Available actions and severity order: WARN (mildest), MUTE, KICK, BAN (strictest).\n");
        sb.append("Consider repeat offenses — escalate for multiple warnings.\n");
        sb.append("<</SYS>>\n\n");
        sb.append("Current violation:\n");
        sb.append("- content: \"").append(truncate(content, 200)).append("\"\n");
        sb.append("- scores: ").append(detection.getLabelScores()).append("\n");
        sb.append("- overall score: ").append(String.format("%.2f", detection.getToxicityScore())).append("\n");
        sb.append("- top category: ").append(detection.getDetectedPhrase()).append("\n\n");

        if (infractions.isEmpty()) {
            sb.append("No prior infractions.\n");
        } else {
            sb.append("Recent infractions (").append(infractions.size()).append(" total):\n");
            for (var inf : infractions) {
                var date = FMT.format(inf.getCreatedAt());
                sb.append("- ").append(date).append(": ")
                    .append(inf.getActionType()).append(" — \"").append(inf.getReason()).append("\"\n");
            }
        }
        sb.append("\nTotal warnings on record: ").append(totalWarnings).append("\n");
        sb.append("[/INST]");

        return sb.toString();
    }

    private PunishmentRecommendation parseResponse(String raw, DetectionResult detection, long totalWarnings) {
        try {
            var root = MAPPER.readTree(raw);
            var text = root.get("response").asText().strip();

            int jsonStart = text.indexOf('{');
            int jsonEnd = text.lastIndexOf('}');
            if (jsonStart != -1 && jsonEnd != -1) {
                var json = text.substring(jsonStart, jsonEnd + 1);
                var parsed = MAPPER.readTree(json);
                var actionStr = parsed.get("action").asText("WARN");
                var reason = parsed.get("reason").asText("violation detected");
                var action = parseAction(actionStr);
                log.info("Punishment AI: action={}, reason=\"{}\"", action, reason);
                return new PunishmentRecommendation(action, defaultDuration(action), reason);
            }

            log.warn("Could not parse punishment AI response: {}", truncate(text, 100));
        } catch (Exception e) {
            log.warn("Failed to parse punishment AI response: {}", e.getMessage());
        }
        return fallback(detection, totalWarnings);
    }

    private PunishmentRecommendation fallback(DetectionResult detection, long totalWarnings) {
        var labelAction = labelConfig.getHighestActionForLabels(detection.getLabelScores());
        var action = labelAction != null ? labelAction : ActionType.WARN;
        if (totalWarnings >= 3) {
            action = totalWarnings >= 5 ? ActionType.KICK : ActionType.MUTE;
        }
        log.info("Punishment fallback: action={} (totalWarnings={})", action, totalWarnings);
        return new PunishmentRecommendation(action, defaultDuration(action), "automated moderation");
    }

    private static ActionType parseAction(String s) {
        return switch (s.toUpperCase()) {
            case "MUTE" -> ActionType.MUTE;
            case "KICK" -> ActionType.KICK;
            case "BAN" -> ActionType.BAN;
            default -> ActionType.WARN;
        };
    }

    private static Duration defaultDuration(ActionType action) {
        return action == ActionType.MUTE ? Duration.ofHours(1) : Duration.ZERO;
    }

    private static String truncate(String s, int max) {
        if (s == null) return "";
        return s.length() <= max ? s : s.substring(0, max) + "...";
    }

    private record OllamaRequest(String model, String prompt, boolean stream) {}
}
