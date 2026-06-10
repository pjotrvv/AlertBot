package nl.hu.s3.alertbot.discord.application;

import net.dv8tion.jda.api.Permission;
import net.dv8tion.jda.api.events.interaction.command.SlashCommandInteractionEvent;
import net.dv8tion.jda.api.interactions.commands.OptionType;
import net.dv8tion.jda.api.interactions.commands.build.SubcommandData;
import nl.hu.s3.alertbot.common.application.AlertEmbed;
import nl.hu.s3.alertbot.common.application.DiscordUtils;
import nl.hu.s3.alertbot.common.application.PrivacyService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

@Component
public class PrivacyCommand implements SlashCommandHandler {

    private static final Logger log = LoggerFactory.getLogger(PrivacyCommand.class);

    private final PrivacyService privacyService;

    public PrivacyCommand(PrivacyService privacyService) {
        this.privacyService = privacyService;
    }

    @Override
    public String getSubcommandName() {
        return "privacy";
    }

    @Override
    public SubcommandData getSubcommandData() {
        return new SubcommandData("privacy", "Manage your data (export or delete)")
            .addOption(OptionType.STRING, "action", "What to do: export or delete", true)
            .addOption(OptionType.USER, "user", "User whose data to manage", true);
    }

    @Override
    public void handle(SlashCommandInteractionEvent event) {
        var member = event.getMember();
        if (member == null || !member.hasPermission(Permission.MODERATE_MEMBERS)) {
            event.replyEmbeds(AlertEmbed.permissionError("MODERATE_MEMBERS"))
                .setEphemeral(true).queue();
            return;
        }

        var action = event.getOption("action").getAsString().toLowerCase().trim();
        var targetUser = event.getOption("user").getAsUser();
        var targetUserId = DiscordUtils.toUuid(targetUser.getId());

        if ("export".equals(action)) {
            handleExport(event, targetUser, targetUserId);
        } else if ("delete".equals(action)) {
            handleDelete(event, targetUser, targetUserId);
        } else {
            event.replyEmbeds(AlertEmbed.error("Action must be `export` or `delete`."))
                .setEphemeral(true).queue();
        }
    }

    private void handleExport(SlashCommandInteractionEvent event, net.dv8tion.jda.api.entities.User targetUser, java.util.UUID targetUserId) {
        event.deferReply(true).queue();
        var report = privacyService.exportData(targetUserId);
        var summary = "**Data Export for** %s\n\n".formatted(targetUser.getAsMention())
            + "**Profanity Checks:** %d\n".formatted(report.checks().size())
            + "**Moderation Actions:** %d\n".formatted(report.actions().size())
            + "**Audit Logs:** %d\n".formatted(report.logs().size())
            + "**Total Records:** %d\n".formatted(report.totalRecords());

        if (report.totalRecords() == 0) {
            event.getHook().sendMessageEmbeds(
                AlertEmbed.success("No data found for %s.".formatted(targetUser.getAsMention()))
            ).queue();
        } else {
            event.getHook().sendMessage(summary).queue();
        }
        log.info("PRIVACY_EXPORT target={} records={}", targetUserId, report.totalRecords());
    }

    private void handleDelete(SlashCommandInteractionEvent event, net.dv8tion.jda.api.entities.User targetUser, java.util.UUID targetUserId) {
        event.deferReply(true).queue();
        var report = privacyService.exportData(targetUserId);

        if (report.totalRecords() == 0) {
            event.getHook().sendMessageEmbeds(
                AlertEmbed.success("No data to delete for %s.".formatted(targetUser.getAsMention()))
            ).queue();
            return;
        }

        privacyService.deleteData(targetUserId);
        event.getHook().sendMessageEmbeds(
            AlertEmbed.success("Deleted %d records for %s.".formatted(
                report.totalRecords(), targetUser.getAsMention()))
        ).queue();
        log.info("PRIVACY_DELETE target={} records={}", targetUserId, report.totalRecords());
    }
}
