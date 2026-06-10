package nl.hu.s3.alertbot.feedback.application;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import nl.hu.s3.alertbot.common.BaseUnitTest;
import nl.hu.s3.alertbot.feedback.data.FeedbackRepository;
import nl.hu.s3.alertbot.feedback.domain.Feedback;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.mockito.Mock;
import java.util.UUID;

@DisplayName("FeedbackService")
class FeedbackServiceTest extends BaseUnitTest {

    @Mock
    private FeedbackRepository repository;

    private FeedbackService service;

    @BeforeEach
    void setUp() {
        service = new FeedbackService(repository);
    }

    @Nested
    @DisplayName("submit")
    class Submit {

        @Test
        @DisplayName("saves and returns feedback")
        void savesFeedback() {
            var userId = UUID.randomUUID();
            var guildId = UUID.randomUUID();
            var saved = new Feedback(userId, guildId, "great bot!");
            when(repository.save(any())).thenReturn(saved);

            var result = service.submit(userId, guildId, "great bot!");

            assertEquals("great bot!", result.getMessage());
            assertEquals(userId, result.getUserId());
            assertEquals(guildId, result.getGuildId());
            verify(repository).save(any());
        }
    }
}
