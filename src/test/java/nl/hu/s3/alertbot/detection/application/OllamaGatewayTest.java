package nl.hu.s3.alertbot.detection.application;

import static org.junit.jupiter.api.Assertions.*;
import nl.hu.s3.alertbot.common.BaseUnitTest;
import nl.hu.s3.alertbot.detection.domain.ProfanityDictionary;
import okhttp3.OkHttpClient;
import okhttp3.mockwebserver.MockResponse;
import okhttp3.mockwebserver.MockWebServer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import java.time.Duration;
import java.util.List;
import java.util.Map;

@DisplayName("OllamaGateway")
class OllamaGatewayTest extends BaseUnitTest {

    private MockWebServer server;
    private OllamaGateway gateway;
    private ProfanityDictionary emptyDict;

    @BeforeEach
    void setUp() {
        emptyDict = new ProfanityDictionary(Map.of());
        server = new MockWebServer();
        var client = new OkHttpClient.Builder()
            .connectTimeout(Duration.ofSeconds(5))
            .readTimeout(Duration.ofSeconds(5))
            .build();
        gateway = new OllamaGateway(client, server.url("").toString(), "test-model", emptyDict);
    }

    @AfterEach
    void tearDown() throws Exception {
        server.shutdown();
    }

    @Nested
    @DisplayName("analyze")
    class Analyze {

        @Test
        @DisplayName("returns profane result with labels")
        void returnsProfaneWithLabels() throws Exception {
            server.enqueue(new MockResponse()
                .setBody("""
                    {"response": "{\\"toxic\\": true, \\"score\\": 0.95, \\"reason\\": \\"hate\\", \\"labels\\": {\\"sexual\\": 0.1, \\"hate\\": 0.95, \\"violence\\": 0.0, \\"harassment\\": 0.2, \\"profanity\\": 0.5}}"}
                    """));

            var result = gateway.analyze("fuck you").join();

            assertTrue(result.isProfane());
            assertEquals(0.95, result.getToxicityScore(), 0.01);
            assertEquals("hate", result.getDetectedPhrase());
            assertEquals(0.95, result.getLabelScores().get("hate"), 0.01);
            assertEquals(0.5, result.getLabelScores().get("profanity"), 0.01);
            assertEquals(5, result.getLabelScores().size());
        }

        @Test
        @DisplayName("returns clean result when LLM classifies as non-toxic")
        void returnsCleanForNonToxicContent() throws Exception {
            server.enqueue(new MockResponse()
                .setBody("""
                    {"response": "{\\"toxic\\": false, \\"score\\": 0.02, \\"reason\\": \\"none\\", \\"labels\\": {\\"sexual\\": 0.0, \\"hate\\": 0.0, \\"violence\\": 0.0, \\"harassment\\": 0.0, \\"profanity\\": 0.02}}"}
                    """));

            var result = gateway.analyze("hello world").join();

            assertFalse(result.isProfane());
            assertEquals(0.02, result.getToxicityScore(), 0.01);
        }

        @Test
        @DisplayName("returns sentiment fields from LLM response")
        void returnsSentimentFields() throws Exception {
            server.enqueue(new MockResponse()
                .setBody("""
                    {"response": "{\\"toxic\\": true, \\"score\\": 0.95, \\"reason\\": \\"hate\\", \\"labels\\": {\\"hate\\": 0.95}, \\"sentiment\\": \\"negative\\", \\"sentiment_score\\": -0.8}"}
                    """));

            var result = gateway.analyze("you are terrible").join();

            assertTrue(result.isProfane());
            assertEquals("negative", result.getSentiment());
            assertEquals(-0.8, result.getSentimentScore(), 0.01);
        }

        @Test
        @DisplayName("defaults sentiment to neutral when not provided")
        void defaultsSentimentWhenMissing() throws Exception {
            server.enqueue(new MockResponse()
                .setBody("""
                    {"response": "{\\"toxic\\": false, \\"score\\": 0.0, \\"reason\\": \\"none\\", \\"labels\\": {\\"profanity\\": 0.0}}"}
                    """));

            var result = gateway.analyze("hello world").join();

            assertEquals("neutral", result.getSentiment());
            assertEquals(0.0, result.getSentimentScore(), 0.01);
        }

        @Test
        @DisplayName("handles malformed JSON response gracefully")
        void handlesMalformedResponse() throws Exception {
            server.enqueue(new MockResponse()
                .setBody("{\"response\": \"I don't know what you mean\"}"));

            var result = gateway.analyze("test").join();

            assertFalse(result.isProfane());
            assertEquals(0.0, result.getToxicityScore());
        }

        @Test
        @DisplayName("handles server error gracefully")
        void handlesServerError() throws Exception {
            server.enqueue(new MockResponse().setResponseCode(500));

            var result = gateway.analyze("test").join();

            assertFalse(result.isProfane());
            assertEquals(0.0, result.getToxicityScore());
        }

        @Test
        @DisplayName("handles timeout gracefully")
        void handlesTimeout() throws Exception {
            server.enqueue(new MockResponse()
                .setBody("{\"response\": \"ok\"}")
                .setHeadersDelay(3, java.util.concurrent.TimeUnit.SECONDS));

            var unreachable = new OkHttpClient.Builder()
                .connectTimeout(Duration.ofMillis(50))
                .readTimeout(Duration.ofMillis(100))
                .build();
            var unreachableGateway = new OllamaGateway(unreachable, "http://localhost:1", "test-model", emptyDict);

            var result = unreachableGateway.analyze("test").join();

            assertFalse(result.isProfane());
            assertEquals(0.0, result.getToxicityScore());
        }
    }

    @Nested
    @DisplayName("analyzeBatch")
    class AnalyzeBatch {

        @Test
        @DisplayName("returns list of results from batch response")
        void returnsBatchResults() throws Exception {
            server.enqueue(new MockResponse()
                .setBody("""
                    {"response": "[{\\"toxic\\": true, \\"score\\": 0.95, \\"reason\\": \\"hate\\", \\"labels\\": {\\"sexual\\": 0.0, \\"hate\\": 0.95, \\"violence\\": 0.0, \\"harassment\\": 0.0, \\"profanity\\": 0.5}}, {\\"toxic\\": false, \\"score\\": 0.02, \\"reason\\": \\"none\\", \\"labels\\": {\\"sexual\\": 0.0, \\"hate\\": 0.0, \\"violence\\": 0.0, \\"harassment\\": 0.0, \\"profanity\\": 0.02}}]"}
                    """));

            var results = gateway.analyzeBatch(List.of("fuck you", "hello world")).join();

            assertEquals(2, results.size());
            assertTrue(results.get(0).isProfane());
            assertEquals(0.95, results.get(0).getToxicityScore(), 0.01);
            assertFalse(results.get(1).isProfane());
            assertEquals(0.0, results.get(1).getToxicityScore(), 0.01);
        }

        @Test
        @DisplayName("returns sentiment in batch results")
        void returnsBatchSentiment() throws Exception {
            server.enqueue(new MockResponse()
                .setBody("""
                    {"response": "[{\\"toxic\\": true, \\"score\\": 0.9, \\"reason\\": \\"hate\\", \\"labels\\": {\\"hate\\": 0.9}, \\"sentiment\\": \\"negative\\", \\"sentiment_score\\": -0.9}, {\\"toxic\\": false, \\"score\\": 0.0, \\"reason\\": \\"none\\", \\"labels\\": {}, \\"sentiment\\": \\"neutral\\", \\"sentiment_score\\": 0.0}]"}
                    """));

            var results = gateway.analyzeBatch(List.of("bad", "ok")).join();

            assertEquals(2, results.size());
            assertEquals("negative", results.get(0).getSentiment());
            assertEquals(-0.9, results.get(0).getSentimentScore(), 0.01);
            assertEquals("neutral", results.get(1).getSentiment());
            assertEquals(0.0, results.get(1).getSentimentScore(), 0.01);
        }

        @Test
        @DisplayName("falls back to per-item when batch parse fails")
        void fallbackOnParseFailure() throws Exception {
            server.enqueue(new MockResponse()
                .setBody("{\"response\": \"I don't know\"}"));

            var results = gateway.analyzeBatch(List.of("hello", "world")).join();

            assertEquals(2, results.size());
            assertFalse(results.get(0).isProfane());
            assertFalse(results.get(1).isProfane());
        }

        @Test
        @DisplayName("returns empty list for empty input")
        void emptyInput() {
            var results = gateway.analyzeBatch(List.of()).join();
            assertTrue(results.isEmpty());
        }
    }
}
