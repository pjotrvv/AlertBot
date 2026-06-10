package nl.hu.s3.alertbot.detection.application;

import nl.hu.s3.alertbot.detection.domain.ProfanityDictionary;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class DetectionConfig {

    @Bean
    public ProfanityDictionary profanityDictionary() {
        return new ProfanityDictionary();
    }
}
