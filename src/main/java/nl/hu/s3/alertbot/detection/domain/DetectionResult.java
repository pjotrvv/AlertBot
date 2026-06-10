package nl.hu.s3.alertbot.detection.domain;

import jakarta.persistence.Embeddable;
import jakarta.persistence.Transient;
import java.util.Collections;
import java.util.Map;
import java.util.Objects;

@Embeddable
public class DetectionResult {

    private boolean profane;
    private double toxicityScore;
    private String detectedPhrase;
    private String sentiment;
    private double sentimentScore;

    @Transient
    private Map<String, Double> labelScores;

    protected DetectionResult() {}

    public DetectionResult(boolean profane, double toxicityScore, String detectedPhrase) {
        this(profane, toxicityScore, detectedPhrase, Collections.emptyMap(), "neutral", 0.0);
    }

    public DetectionResult(boolean profane, double toxicityScore, String detectedPhrase,
                           Map<String, Double> labelScores) {
        this(profane, toxicityScore, detectedPhrase, labelScores, "neutral", 0.0);
    }

    public DetectionResult(boolean profane, double toxicityScore, String detectedPhrase,
                           Map<String, Double> labelScores, String sentiment, double sentimentScore) {
        this.profane = profane;
        this.toxicityScore = toxicityScore;
        this.detectedPhrase = detectedPhrase;
        this.labelScores = labelScores != null ? Map.copyOf(labelScores) : Collections.emptyMap();
        this.sentiment = sentiment != null ? sentiment : "neutral";
        this.sentimentScore = sentimentScore;
    }

    public boolean isProfane() { return profane; }
    public double getToxicityScore() { return toxicityScore; }
    public String getDetectedPhrase() { return detectedPhrase; }
    public String getSentiment() { return sentiment; }
    public double getSentimentScore() { return sentimentScore; }
    public Map<String, Double> getLabelScores() { return labelScores; }

    public double getHighestLabelScore() {
        return labelScores.values().stream().mapToDouble(d -> d).max().orElse(toxicityScore);
    }

    public boolean exceedsThreshold(double threshold) {
        return toxicityScore >= threshold;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof DetectionResult that)) return false;
        return profane == that.profane
            && Double.compare(toxicityScore, that.toxicityScore) == 0
            && Double.compare(sentimentScore, that.sentimentScore) == 0
            && Objects.equals(detectedPhrase, that.detectedPhrase)
            && Objects.equals(sentiment, that.sentiment)
            && Objects.equals(labelScores, that.labelScores);
    }

    @Override
    public int hashCode() {
        return Objects.hash(profane, toxicityScore, detectedPhrase, sentiment, sentimentScore, labelScores);
    }
}
