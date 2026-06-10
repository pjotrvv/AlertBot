package nl.hu.s3.alertbot.moderation.domain;

import java.time.Duration;
import java.util.Objects;

public class EscalationRule {

    private final int warningCount;
    private final Duration withinWindow;
    private final ActionType escalateAction;

    public EscalationRule(int warningCount, Duration withinWindow, ActionType escalateAction) {
        this.warningCount = warningCount;
        this.withinWindow = withinWindow;
        this.escalateAction = escalateAction;
    }

    public int getWarningCount() { return warningCount; }
    public Duration getWithinWindow() { return withinWindow; }
    public ActionType getEscalateAction() { return escalateAction; }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof EscalationRule that)) return false;
        return warningCount == that.warningCount
            && Objects.equals(withinWindow, that.withinWindow)
            && escalateAction == that.escalateAction;
    }

    @Override
    public int hashCode() {
        return Objects.hash(warningCount, withinWindow, escalateAction);
    }

    @Override
    public String toString() {
        return "EscalationRule{warnings=" + warningCount + ", window=" + withinWindow
            + ", action=" + escalateAction + "}";
    }
}
