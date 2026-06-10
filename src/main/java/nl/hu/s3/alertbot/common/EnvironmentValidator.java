package nl.hu.s3.alertbot.common;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.env.EnvironmentPostProcessor;
import org.springframework.core.env.ConfigurableEnvironment;

public class EnvironmentValidator implements EnvironmentPostProcessor {

    private static final Logger log = LoggerFactory.getLogger(EnvironmentValidator.class);
    private static final int EXIT_CODE = 86;

    private static final String[][] REQUIRED_VARS = {
        {"DISCORD_TOKEN",   "Discord Bot Token"},
        {"AI_API_KEY",      "AI Provider API Key"},
    };

    @Override
    public void postProcessEnvironment(ConfigurableEnvironment env, SpringApplication app) {
        if (Boolean.getBoolean("env.validator.skip")) {
            log.info("env.validator.skip=true — skipping environment validation");
            return;
        }

        boolean missing = false;
        for (var pair : REQUIRED_VARS) {
            var key = pair[0];
            var value = env.getProperty(key);
            if (value == null || value.isBlank()) {
                log.error("MISSING REQUIRED ENVIRONMENT VARIABLE: {} ({})", key, pair[1]);
                missing = true;
            }
        }
        if (missing) {
            log.error("Terminating application: required environment variables are not set.");
            System.exit(EXIT_CODE);
        }
    }
}
