package nl.hu.s3.alertbot.discord.application;

import net.dv8tion.jda.api.Permission;
import net.dv8tion.jda.api.events.interaction.command.SlashCommandInteractionEvent;
import net.dv8tion.jda.api.interactions.commands.OptionType;
import net.dv8tion.jda.api.interactions.commands.build.SubcommandData;
import nl.hu.s3.alertbot.common.application.AlertEmbed;
import nl.hu.s3.alertbot.common.application.DiscordUtils;
import nl.hu.s3.alertbot.moderation.application.ModerationService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

@Component
public class InfractionsCommand implements SlashCommandHandler {

    private static final Logger log = LoggerFactory.getLogger(InfractionsCommand.class);

    private final ModerationService moderationService;

    public InfractionsCommand(ModerationService moderationService) {
        this.moderationService = moderationService;
    }

    @Override
    public String getSubcommandName() {
        return "infractions";
    }

    @Override
    public SubcommandData getSubcommandData() {
        return new SubcommandData("infractions", "View a member's infraction history")
            .addOption(OptionType.USER, "user", "Member to look up", true);
    }

    @Override
    public void handle(SlashCommandInteractionEvent event) {
        var member = event.getMember();
        if (member == null || !member.hasPermission(Permission.MODERATE_MEMBERS)) {
            event.replyEmbeds(AlertEmbed.permissionError("MODERATE_MEMBERS"))
                .setEphemeral(true).queue();
            return;
        }

        event.deferReply(true).queue();
        var targetUser = event.getOption("user").getAsUser();
        var guild = event.getGuild();
        var guildId = guild.getId();

        var actions = moderationService.getActionsForUser(
            DiscordUtils.toUuid(targetUser.getId()));

        if (actions.isEmpty()) {
            event.getHook().sendMessage("No infractions found for " + targetUser.getAsMention())
                .queue();
            return;
        }

        var embed = AlertEmbed.infractions(targetUser.getAsMention(), actions);
        event.getHook().sendMessageEmbeds(embed).queue();
        log.info("SLASH infractions target={} guild={} count={}",
            targetUser.getId(), guildId, actions.size());
    }
}
