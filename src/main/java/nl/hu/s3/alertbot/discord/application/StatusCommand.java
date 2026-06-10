package nl.hu.s3.alertbot.discord.application;

import net.dv8tion.jda.api.events.interaction.command.SlashCommandInteractionEvent;
import net.dv8tion.jda.api.interactions.commands.build.SubcommandData;
import nl.hu.s3.alertbot.common.application.AlertEmbed;
import nl.hu.s3.alertbot.moderation.application.QuietModeService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import java.time.Duration;
import java.time.Instant;

@Component
public class StatusCommand implements SlashCommandHandler {

    private static final Logger log = LoggerFactory.getLogger(StatusCommand.class);

    private final QuietModeService quietModeService;

    public StatusCommand(QuietModeService quietModeService) {
        this.quietModeService = quietModeService;
    }

    @Override
    public String getSubcommandName() {
        return "status";
    }

    @Override
    public SubcommandData getSubcommandData() {
        return new SubcommandData("status", "Show AlertBot status and quiet mode state");
    }

    @Override
    public void handle(SlashCommandInteractionEvent event) {
        event.deferReply().queue();
        var guildId = event.getGuild().getId();
        var quietExpiry = quietModeService.getExpiry(guildId);

        var quietActive = quietExpiry.isPresent();
        var remainingMinutes = quietActive
            ? Duration.between(Instant.now(), quietExpiry.get()).toMinutes()
            : 0L;
        var ping = event.getJDA().getGatewayPing();
        var memberCount = event.getGuild().getMemberCount();

        var embed = AlertEmbed.status(quietActive, remainingMinutes, ping, memberCount);
        event.getHook().sendMessageEmbeds(embed).queue();
        log.info("SLASH status guild={}", guildId);
    }
}
