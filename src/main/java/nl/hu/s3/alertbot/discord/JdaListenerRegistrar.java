package nl.hu.s3.alertbot.discord;

import jakarta.annotation.PostConstruct;
import net.dv8tion.jda.api.JDA;
import nl.hu.s3.alertbot.discord.application.DiscordEventListener;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import java.util.Optional;

@Component
public class JdaListenerRegistrar {

    private static final Logger log = LoggerFactory.getLogger(JdaListenerRegistrar.class);

    private final JDA jda;
    private final DiscordEventListener listener;

    public JdaListenerRegistrar(Optional<JDA> jda, DiscordEventListener listener) {
        this.jda = jda.orElse(null);
        this.listener = listener;
    }

    @PostConstruct
    void register() {
        if (jda == null) {
            log.info("JDA not available, skipping listener registration");
            return;
        }
        try {
            jda.addEventListener(listener);
            log.info("Registered DiscordEventListener with JDA");
        } catch (Exception e) {
            log.warn("Could not register listener with JDA: {}", e.getMessage());
        }
    }
}
