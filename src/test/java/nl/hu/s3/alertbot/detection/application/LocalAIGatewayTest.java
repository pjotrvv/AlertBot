package nl.hu.s3.alertbot.detection.application;

import static org.junit.jupiter.api.Assertions.*;
import nl.hu.s3.alertbot.common.BaseUnitTest;
import nl.hu.s3.alertbot.detection.domain.ProfanityDictionary;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

@DisplayName("LocalAIGateway")
class LocalAIGatewayTest extends BaseUnitTest {

    private LocalAIGateway gateway;

    @BeforeEach
    void setUp() {
        gateway = new LocalAIGateway(new ProfanityDictionary());
    }

    @Nested
    @DisplayName("analyze")
    class Analyze {

        @Test
        @DisplayName("detects explicit profanity")
        void detectsExplicitProfanity() {
            var result = gateway.analyze("fuck you").join();
            assertTrue(result.isProfane());
            assertTrue(result.getToxicityScore() >= 0.9);
        }

        @Test
        @DisplayName("returns clean for harmless text")
        void cleanForHarmlessText() {
            var result = gateway.analyze("hello world").join();
            assertFalse(result.isProfane());
            assertEquals(0.0, result.getToxicityScore());
        }

        @Test
        @DisplayName("detects leetspeak with digit substitution")
        void detectsLeetspeak() {
            var result = gateway.analyze("fuck y0u").join();
            assertTrue(result.isProfane());
        }

        @Test
        @DisplayName("returns clean for null or empty input")
        void cleanForEmptyInput() {
            var nullResult = gateway.analyze(null).join();
            assertFalse(nullResult.isProfane());
            assertEquals(0.0, nullResult.getToxicityScore());

            var blankResult = gateway.analyze("   ").join();
            assertFalse(blankResult.isProfane());
            assertEquals(0.0, blankResult.getToxicityScore());
        }

        @Test
        @DisplayName("returns the detected phrase")
        void returnsDetectedPhrase() {
            var result = gateway.analyze("you bastard").join();
            assertTrue(result.isProfane());
            assertNotNull(result.getDetectedPhrase());
        }
    }
}
