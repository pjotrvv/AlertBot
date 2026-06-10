package nl.hu.s3.alertbot.detection.domain;

import static org.junit.jupiter.api.Assertions.*;
import nl.hu.s3.alertbot.common.BaseUnitTest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

@DisplayName("ProfanityDictionary")
class ProfanityDictionaryTest extends BaseUnitTest {

    private ProfanityDictionary dictionary;

    @BeforeEach
    void setUp() {
        dictionary = new ProfanityDictionary();
    }

    @Nested
    @DisplayName("normalize")
    class Normalize {

        @Test
        @DisplayName("converts to lowercase")
        void convertsToLowercase() {
            assertEquals("hello", dictionary.normalize("HELLO"));
        }

        @Test
        @DisplayName("decodes leetspeak digits")
        void decodesLeetspeak() {
            assertEquals("ass", dictionary.normalize("4ss"));
            assertEquals("hello", dictionary.normalize("h3ll0"));
            assertEquals("shit", dictionary.normalize("sh1t"));
        }

        @Test
        @DisplayName("strips non-letter characters like punctuation")
        void stripsNonLetters() {
            assertEquals("hello", dictionary.normalize("h3ll@o!"));
        }

        @Test
        @DisplayName("returns empty string for null input")
        void returnsEmptyForNull() {
            assertEquals("", dictionary.normalize(null));
        }
    }

    @Nested
    @DisplayName("findMatches")
    class FindMatches {

        @Test
        @DisplayName("finds known profanity in text")
        void findsKnownWord() {
            var matches = dictionary.findMatches("this is shit");
            assertTrue(matches.contains("shit"));
        }

        @Test
        @DisplayName("does not match partial words")
        void noPartialMatches() {
            var matches = dictionary.findMatches("shitting on");
            assertFalse(matches.contains("shit"));
            assertTrue(matches.contains("shitting"));
        }

        @Test
        @DisplayName("returns empty for clean text")
        void emptyForCleanText() {
            assertTrue(dictionary.findMatches("hello world").isEmpty());
        }

        @Test
        @DisplayName("matches multiple profane words")
        void matchesMultiple() {
            var matches = dictionary.findMatches("fuck this shit");
            assertTrue(matches.contains("fuck"));
            assertTrue(matches.contains("shit"));
        }
    }

    @Nested
    @DisplayName("severityOf")
    class SeverityOf {

        @Test
        @DisplayName("returns high severity for severe words")
        void highForSevere() {
            assertTrue(dictionary.severityOf("nigger") >= 0.95);
        }

        @Test
        @DisplayName("returns low severity for mild words")
        void lowForMild() {
            assertTrue(dictionary.severityOf("crap") < 0.5);
        }

        @Test
        @DisplayName("returns zero for unknown words")
        void zeroForUnknown() {
            assertEquals(0.0, dictionary.severityOf("hello"));
        }
    }
}
