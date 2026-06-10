package nl.hu.s3.alertbot.moderation.application;

import nl.hu.s3.alertbot.moderation.domain.ActionType;
import nl.hu.s3.alertbot.moderation.domain.EscalationRule;
import java.time.Duration;
import java.util.List;

public class ModerationConfig {

    private double warnThreshold = 0.35;
    private double muteThreshold = 0.65;
    private double kickThreshold = 0.80;
    private double banThreshold = 0.85;
    private Duration muteDuration = Duration.ofHours(1);
    private LabelConfig labelConfig = new LabelConfig();
    private List<EscalationRule> escalationRules = List.of(
        new EscalationRule(3, Duration.ofHours(24), ActionType.MUTE)
    );

    public ModerationConfig() {}

    public double getWarnThreshold() { return warnThreshold; }
    public void setWarnThreshold(double warnThreshold) { this.warnThreshold = warnThreshold; }

    public double getMuteThreshold() { return muteThreshold; }
    public void setMuteThreshold(double muteThreshold) { this.muteThreshold = muteThreshold; }

    public double getKickThreshold() { return kickThreshold; }
    public void setKickThreshold(double kickThreshold) { this.kickThreshold = kickThreshold; }

    public double getBanThreshold() { return banThreshold; }
    public void setBanThreshold(double banThreshold) { this.banThreshold = banThreshold; }

    public Duration getMuteDuration() { return muteDuration; }
    public void setMuteDuration(Duration muteDuration) { this.muteDuration = muteDuration; }

    public LabelConfig getLabelConfig() { return labelConfig; }
    public void setLabelConfig(LabelConfig labelConfig) { this.labelConfig = labelConfig; }

    public List<EscalationRule> getEscalationRules() { return escalationRules; }
    public void setEscalationRules(List<EscalationRule> escalationRules) { this.escalationRules = escalationRules; }
}
