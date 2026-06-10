package nl.hu.s3.alertbot.moderation.application;

import nl.hu.s3.alertbot.moderation.domain.ActionType;
import java.util.LinkedHashMap;
import java.util.Map;

public class LabelConfig {

    private final Map<String, LabelRule> rules;

    public LabelConfig() {
        this.rules = new LinkedHashMap<>();
        rules.put("sexual", new LabelRule(0.35, ActionType.WARN));
        rules.put("hate", new LabelRule(0.35, ActionType.KICK));
        rules.put("violence", new LabelRule(0.35, ActionType.BAN));
        rules.put("harassment", new LabelRule(0.35, ActionType.MUTE));
        rules.put("profanity", new LabelRule(0.35, ActionType.WARN));
    }

    public LabelConfig(Map<String, LabelRule> rules) {
        this.rules = new LinkedHashMap<>(rules);
    }

    public Map<String, LabelRule> getRules() {
        return Map.copyOf(rules);
    }

    public ActionType getActionForLabel(String label, double score) {
        var rule = rules.get(label);
        if (rule != null && score >= rule.threshold()) {
            return rule.action();
        }
        return null;
    }

    public ActionType getHighestActionForLabels(Map<String, Double> labelScores) {
        if (labelScores == null || labelScores.isEmpty()) return null;
        ActionType highest = null;
        int highestOrdinal = -1;
        for (var entry : labelScores.entrySet()) {
            var action = getActionForLabel(entry.getKey(), entry.getValue());
            if (action != null && action.ordinal() > highestOrdinal) {
                highest = action;
                highestOrdinal = action.ordinal();
            }
        }
        return highest;
    }

    public record LabelRule(double threshold, ActionType action) {}
}
