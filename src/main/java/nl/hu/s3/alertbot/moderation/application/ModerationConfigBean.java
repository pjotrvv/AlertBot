package nl.hu.s3.alertbot.moderation.application;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class ModerationConfigBean {

    @Bean
    public ModerationConfig moderationConfig() {
        return new ModerationConfig();
    }

    @Bean
    public LabelConfig labelConfig() {
        return new LabelConfig();
    }
}
