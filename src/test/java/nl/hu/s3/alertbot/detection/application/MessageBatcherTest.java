package nl.hu.s3.alertbot.detection.application;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import nl.hu.s3.alertbot.common.BaseUnitTest;
import nl.hu.s3.alertbot.detection.data.ProfanityCheckRepository;
import nl.hu.s3.alertbot.detection.domain.ContentType;
import nl.hu.s3.alertbot.detection.domain.DetectionResult;
import nl.hu.s3.alertbot.detection.domain.ProfanityCheck;
import nl.hu.s3.alertbot.moderation.application.AllowlistService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.mockito.Mock;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionStatus;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;

@DisplayName("MessageBatcher")
class MessageBatcherTest extends BaseUnitTest {

    @Mock
    private AIGateway aiGateway;

    @Mock
    private ProfanityCheckRepository repository;

    @Mock
    private AllowlistService allowlistService;

    @Mock(lenient = true)
    private PlatformTransactionManager txManager;

    @Mock(lenient = true)
    private TransactionStatus txStatus;

    private MessageBatcher batcher;

    private final UUID userId = UUID.randomUUID();
    private final UUID guildId = UUID.randomUUID();

    @AfterEach
    void tearDown() {
        if (batcher != null) batcher.shutdown();
    }

    private void setUpBatcherWithMocks() {
        lenient().when(allowlistService.containsAny(any(), anyString())).thenReturn(false);
        when(txManager.getTransaction(any())).thenReturn(txStatus);
        batcher = new MessageBatcher(aiGateway, repository, allowlistService, txManager, 50, 2);
    }

    @Nested
    @DisplayName("submit")
    class Submit {

        @Test
        @DisplayName("batches two messages and returns results")
        void batchesMessages() throws Exception {
            setUpBatcherWithMocks();

            when(aiGateway.analyzeBatch(anyList()))
                .thenReturn(CompletableFuture.completedFuture(List.of(
                    new DetectionResult(true, 0.9, "bad"),
                    new DetectionResult(false, 0.1, null)
                )));
            when(repository.save(any())).thenAnswer(inv -> inv.getArgument(0));

            var future1 = batcher.submit(userId, guildId, "bad content", ContentType.MESSAGE);
            var future2 = batcher.submit(userId, guildId, "clean content", ContentType.MESSAGE);

            var check1 = future1.get(2, TimeUnit.SECONDS);
            var check2 = future2.get(2, TimeUnit.SECONDS);

            assertTrue(check1.getResult().isProfane());
            assertEquals(0.9, check1.getResult().getToxicityScore(), 0.01);
            assertFalse(check2.getResult().isProfane());
            verify(aiGateway).analyzeBatch(List.of("bad content", "clean content"));
        }

        @Test
        @DisplayName("skips detection when content is allowlisted")
        void skipsAllowlistedContent() {
            setUpBatcherWithMocks();
            when(allowlistService.containsAny(guildId, "free speech")).thenReturn(true);

            var future = batcher.submit(userId, guildId, "free speech", ContentType.MESSAGE);

            assertDoesNotThrow(() -> {
                var check = future.get(1, TimeUnit.SECONDS);
                assertNotNull(check.getResult());
                assertFalse(check.getResult().isProfane());
            });
            verify(aiGateway, never()).analyzeBatch(anyList());
            verify(aiGateway, never()).analyze(anyString());
        }

        @Test
        @DisplayName("handles batch AI failure gracefully")
        void handlesAiFailure() {
            batcher = new MessageBatcher(aiGateway, repository, allowlistService, txManager, 50, 2);

            when(aiGateway.analyzeBatch(anyList()))
                .thenReturn(CompletableFuture.failedFuture(new RuntimeException("AI error")));

            var future = batcher.submit(userId, guildId, "test", ContentType.MESSAGE);

            assertThrows(Exception.class, () -> future.get(2, TimeUnit.SECONDS));
        }
    }
}
