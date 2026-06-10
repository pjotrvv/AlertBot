package nl.hu.s3.alertbot.discord.application;

import net.dv8tion.jda.api.Permission;
import net.dv8tion.jda.api.events.interaction.command.SlashCommandInteractionEvent;
import net.dv8tion.jda.api.interactions.commands.OptionType;
import net.dv8tion.jda.api.interactions.commands.build.OptionData;
import net.dv8tion.jda.api.interactions.commands.build.SubcommandData;
import nl.hu.s3.alertbot.common.application.AlertEmbed;
import nl.hu.s3.alertbot.moderation.application.QuietModeService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import java.time.Duration;

@Component
public class QuietCommand implements SlashCommandHandler {

    private static final Logger log = LoggerFactory.getLogger(QuietCommand.class);

    private final QuietModeService quietModeService;

    public QuietCommand(QuietModeService quietModeService) {
        this.quietModeService = quietModeService;
    }

    @Override
    public String getSubcommandName() {
        return "quiet";
    }

    @Override
    public SubcommandData getSubcommandData() {
        return new SubcommandData("quiet", "Temporarily suppress automatic moderation actions")
            .addOptions(new OptionData(OptionType.INTEGER, "minutes", "Duration in minutes (1-1440)", true)
                .setMinValue(1)
                .setMaxValue(1440));
    }

    @Override
    public void handle(SlashCommandInteractionEvent event) {
        var member = event.getMember();
        if (member == null || !member.hasPermission(Permission.MODERATE_MEMBERS)) {
            event.replyEmbeds(AlertEmbed.permissionError("MODERATE_MEMBERS")).setEphemeral(true).queue();
            return;
        }
        event.deferReply().queue();
        var guildId = event.getGuild().getId();
        var minutes = event.getOption("minutes").getAsInt();

        quietModeService.enable(guildId, Duration.ofMinutes(minutes));

        event.getHook().sendMessageEmbeds(AlertEmbed.quietCommand(minutes)).queue();

        log.info("SLASH quiet guild={} minutes={}", guildId, minutes);
    }
}
