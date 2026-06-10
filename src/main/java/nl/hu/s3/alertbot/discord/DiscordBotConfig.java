package nl.hu.s3.alertbot.discord;

import net.dv8tion.jda.api.JDA;
import net.dv8tion.jda.api.JDABuilder;
import net.dv8tion.jda.api.entities.Activity;
import net.dv8tion.jda.api.requests.GatewayIntent;
import net.dv8tion.jda.api.utils.cache.CacheFlag;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class DiscordBotConfig {

    private static final Logger log = LoggerFactory.getLogger(DiscordBotConfig.class);

    @Bean
    public JDA jda() {
        var token = System.getenv("DISCORD_TOKEN");
        if (token == null || token.isBlank()) {
            log.warn("DISCORD_TOKEN not set — JDA will not start");
            return null;
        }

        try {
            var jda = JDABuilder.createDefault(token)
                .setActivity(Activity.watching("for profanity"))
                .enableIntents(
                    GatewayIntent.GUILD_MESSAGES,
                    GatewayIntent.MESSAGE_CONTENT,
                    GatewayIntent.GUILD_MEMBERS
                )
                .disableCache(CacheFlag.VOICE_STATE, CacheFlag.EMOJI, CacheFlag.STICKER)
                .build();
            jda.awaitReady();
            log.info("JDA connected as {}", jda.getSelfUser().getEffectiveName());
            return jda;
        } catch (Exception e) {
            log.error("Failed to start JDA: {}", e.getMessage());
            return null;
        }
    }
}
