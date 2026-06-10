package nl.hu.s3.alertbot;

import static org.mockito.Mockito.mock;
import nl.hu.s3.alertbot.detection.application.AIGateway;
import nl.hu.s3.alertbot.detection.domain.DetectionResult;
import nl.hu.s3.alertbot.discord.application.LogChannelService;
import nl.hu.s3.alertbot.moderation.application.PunishmentAdvisor;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;
import java.util.concurrent.CompletableFuture;

@TestConfiguration
public class TestConfig {

    @Bean
    public AIGateway aiGateway() {
        return content -> CompletableFuture.completedFuture(new DetectionResult(false, 0.0, null));
    }

    @Bean
    @Primary
    public PunishmentAdvisor punishmentAdvisor() {
        return mock(PunishmentAdvisor.class);
    }

    @Bean
    @Primary
    public LogChannelService logChannelService() {
        return mock(LogChannelService.class);
    }
}
