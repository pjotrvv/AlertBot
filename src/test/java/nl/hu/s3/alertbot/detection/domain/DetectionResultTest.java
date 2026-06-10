package nl.hu.s3.alertbot.detection.domain;

import static org.junit.jupiter.api.Assertions.*;
import nl.hu.s3.alertbot.common.BaseUnitTest;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import java.util.Map;

@DisplayName("DetectionResult")
class DetectionResultTest extends BaseUnitTest {

    @Nested
    @DisplayName("exceedsThreshold")
    class ExceedsThreshold {

        @Test
        @DisplayName("returns true when toxicity score is above threshold")
        void returnsTrueWhenAboveThreshold() {
            var result = new DetectionResult(true, 0.85, "badword");
            assertTrue(result.exceedsThreshold(0.7));
        }

        @Test
        @DisplayName("returns false when toxicity score is below threshold")
        void returnsFalseWhenBelowThreshold() {
            var result = new DetectionResult(false, 0.3, null);
            assertFalse(result.exceedsThreshold(0.7));
        }

        @Test
        @DisplayName("returns true when toxicity score equals threshold")
        void returnsTrueWhenEqualsThreshold() {
            var result = new DetectionResult(true, 0.7, "badword");
            assertTrue(result.exceedsThreshold(0.7));
        }
    }

    @Nested
    @DisplayName("getHighestLabelScore")
    class HighestLabelScore {

        @Test
        @DisplayName("returns overall score when no labels")
        void returnsOverallWhenNoLabels() {
            var result = new DetectionResult(true, 0.7, "bad");
            assertEquals(0.7, result.getHighestLabelScore(), 0.01);
        }

        @Test
        @DisplayName("returns max label score")
        void returnsMaxLabel() {
            var result = new DetectionResult(true, 0.7, "bad",
                Map.of("profanity", 0.5, "hate", 0.9));
            assertEquals(0.9, result.getHighestLabelScore(), 0.01);
        }
    }

    @Nested
    @DisplayName("equality")
    class Equality {

        @Test
        @DisplayName("equal when same values")
        void equalWhenSameValues() {
            var a = new DetectionResult(true, 0.9, "badword");
            var b = new DetectionResult(true, 0.9, "badword");
            assertEquals(a, b);
            assertEquals(a.hashCode(), b.hashCode());
        }

        @Test
        @DisplayName("not equal when different score")
        void notEqualWhenDifferentScore() {
            var a = new DetectionResult(true, 0.9, "badword");
            var b = new DetectionResult(true, 0.8, "badword");
            assertNotEquals(a, b);
        }

        @Test
        @DisplayName("equal when same labels")
        void equalWhenSameLabels() {
            var a = new DetectionResult(true, 0.9, "bad", Map.of("hate", 0.9));
            var b = new DetectionResult(true, 0.9, "bad", Map.of("hate", 0.9));
            assertEquals(a, b);
        }

        @Test
        @DisplayName("not equal when different labels")
        void notEqualWhenDifferentLabels() {
            var a = new DetectionResult(true, 0.9, "bad", Map.of("hate", 0.9));
            var b = new DetectionResult(true, 0.9, "bad", Map.of("violence", 0.9));
            assertNotEquals(a, b);
        }
    }
}
