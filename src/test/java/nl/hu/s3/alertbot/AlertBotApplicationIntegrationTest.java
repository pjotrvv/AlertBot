package nl.hu.s3.alertbot;

import static org.junit.jupiter.api.Assertions.*;
import nl.hu.s3.alertbot.detection.application.ProfanityDetectionService;
import nl.hu.s3.alertbot.moderation.application.ModerationService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;

@SpringBootTest
@Import(TestConfig.class)
@DisplayName("Application context")
class AlertBotApplicationIntegrationTest {

    @Autowired(required = false)
    private ProfanityDetectionService detectionService;

    @Autowired(required = false)
    private ModerationService moderationService;

    @Test
    @DisplayName("loads application context")
    void loadsContext() {
        assertNotNull(detectionService);
        assertNotNull(moderationService);
    }
}
