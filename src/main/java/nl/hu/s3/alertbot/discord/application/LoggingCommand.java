package nl.hu.s3.alertbot.discord.application;

import net.dv8tion.jda.api.Permission;
import net.dv8tion.jda.api.entities.channel.ChannelType;
import net.dv8tion.jda.api.events.interaction.command.SlashCommandInteractionEvent;
import net.dv8tion.jda.api.interactions.commands.OptionType;
import net.dv8tion.jda.api.interactions.commands.build.SubcommandData;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

@Component
public class LoggingCommand implements SlashCommandHandler {

    private static final Logger log = LoggerFactory.getLogger(LoggingCommand.class);

    private final LogChannelService logChannelService;

    public LoggingCommand(LogChannelService logChannelService) {
        this.logChannelService = logChannelService;
    }

    @Override
    public String getSubcommandName() {
        return "logging";
    }

    @Override
    public SubcommandData getSubcommandData() {
        return new SubcommandData("logging", "Set the moderation log channel")
            .addOption(OptionType.CHANNEL, "channel", "Text channel for moderation logs", true);
    }

    @Override
    public void handle(SlashCommandInteractionEvent event) {
        var member = event.getMember();
        if (member == null || !member.hasPermission(Permission.MODERATE_MEMBERS)) {
            event.reply("You need the `MODERATE_MEMBERS` permission to configure logging.")
                .setEphemeral(true).queue();
            return;
        }

        var channel = event.getOption("channel").getAsChannel();
        if (channel.getType() != ChannelType.TEXT) {
            event.reply("Please select a text channel.").setEphemeral(true).queue();
            return;
        }

        event.deferReply().queue();
        var guildId = event.getGuild().getId();
        logChannelService.setChannel(guildId, channel.getIdLong());

        event.getHook().sendMessage("✅ Moderation logs will be sent to " + channel.getAsMention())
            .queue();

        log.info("SLASH logging guild={} channel={}", guildId, channel.getId());
    }
}
