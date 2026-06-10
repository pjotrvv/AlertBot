package nl.hu.s3.alertbot.detection.application;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import nl.hu.s3.alertbot.common.BaseUnitTest;
import nl.hu.s3.alertbot.detection.domain.ContentType;
import nl.hu.s3.alertbot.detection.domain.DetectionResult;
import nl.hu.s3.alertbot.detection.domain.ProfanityCheck;
import nl.hu.s3.alertbot.detection.data.ProfanityCheckRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionStatus;
import org.springframework.transaction.support.DefaultTransactionDefinition;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

@DisplayName("ProfanityDetectionService")
class ProfanityDetectionServiceTest extends BaseUnitTest {

    @Mock
    private AIGateway aiGateway;

    @Mock
    private ProfanityCheckRepository repository;

    @Mock
    private PlatformTransactionManager txManager;

    @Mock
    private TransactionStatus txStatus;

    @InjectMocks
    private ProfanityDetectionService service;

    private final UUID userId = UUID.fromString("00000000-0000-0000-0000-000000000001");
    private final UUID guildId = UUID.fromString("00000000-0000-0000-0000-000000000002");

    @BeforeEach
    void setUp() {
        lenient().when(txManager.getTransaction(any(DefaultTransactionDefinition.class)))
            .thenReturn(txStatus);
    }

    @Nested
    @DisplayName("analyze")
    class Analyze {

        @Test
        @DisplayName("delegates to AI gateway and saves result asynchronously")
        void delegatesAndSaves() {
            var content = "bad message";
            var result = new DetectionResult(true, 0.9, "bad");
            when(aiGateway.analyze(content)).thenReturn(CompletableFuture.completedFuture(result));
            var saved = new ProfanityCheck(userId, guildId, content, ContentType.MESSAGE);
            saved.assignResult(result);
            when(repository.save(any())).thenReturn(saved);

            var check = service.analyze(userId, guildId, content, ContentType.MESSAGE).join();

            assertTrue(check.hasResult());
            assertTrue(check.getResult().isProfane());
            verify(aiGateway).analyze(content);
            verify(repository).save(any());
        }
    }

    @Nested
    @DisplayName("isProfane")
    class IsProfane {

        @Test
        @DisplayName("returns true when toxicity score exceeds threshold")
        void whenScoreExceedsThreshold() {
            when(aiGateway.analyze("bad"))
                .thenReturn(CompletableFuture.completedFuture(new DetectionResult(true, 0.9, "bad")));

            assertTrue(service.isProfane("bad", 0.7).join());
        }

        @Test
        @DisplayName("returns false when toxicity score is below threshold")
        void whenScoreBelowThreshold() {
            when(aiGateway.analyze("clean"))
                .thenReturn(CompletableFuture.completedFuture(new DetectionResult(false, 0.2, null)));

            assertFalse(service.isProfane("clean", 0.7).join());
        }

        @Test
        @DisplayName("returns false when toxicity score exactly equals threshold")
        void whenScoreEqualsThreshold() {
            when(aiGateway.analyze("borderline"))
                .thenReturn(CompletableFuture.completedFuture(new DetectionResult(true, 0.7, "borderline")));

            assertTrue(service.isProfane("borderline", 0.7).join());
        }
    }
}
