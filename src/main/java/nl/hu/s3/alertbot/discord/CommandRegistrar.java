package nl.hu.s3.alertbot.discord;

import jakarta.annotation.PostConstruct;
import net.dv8tion.jda.api.JDA;
import nl.hu.s3.alertbot.discord.application.SlashCommandHandler;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import java.util.List;
import java.util.Optional;

@Component
public class CommandRegistrar {

    private static final Logger log = LoggerFactory.getLogger(CommandRegistrar.class);

    private final Optional<JDA> jda;
    private final List<SlashCommandHandler> handlers;

    public CommandRegistrar(Optional<JDA> jda, List<SlashCommandHandler> handlers) {
        this.jda = jda;
        this.handlers = handlers;
    }

    @PostConstruct
    void register() {
        jda.ifPresentOrElse(j -> {
            var command = j.upsertCommand("alert", "AlertBot moderation commands");
            for (var handler : handlers) {
                command.addSubcommands(handler.getSubcommandData());
            }
            command.queue(s -> log.info("Registered /alert command with {} subcommands", handlers.size()),
                e -> log.warn("Failed to register /alert command: {}", e.getMessage()));
        }, () -> log.info("JDA not available, skipping command registration"));
    }
}
