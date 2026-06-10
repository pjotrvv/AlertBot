package nl.hu.s3.alertbot.discord.application;

import net.dv8tion.jda.api.Permission;
import net.dv8tion.jda.api.events.interaction.command.SlashCommandInteractionEvent;
import net.dv8tion.jda.api.interactions.commands.OptionType;
import net.dv8tion.jda.api.interactions.commands.build.SubcommandData;
import nl.hu.s3.alertbot.common.application.AuditService;
import nl.hu.s3.alertbot.common.application.AlertEmbed;
import nl.hu.s3.alertbot.common.application.DiscordUtils;
import nl.hu.s3.alertbot.moderation.application.DiscordModerationExecutor;
import nl.hu.s3.alertbot.moderation.application.ModerationService;
import nl.hu.s3.alertbot.moderation.domain.ActionType;
import nl.hu.s3.alertbot.moderation.domain.SeverityLevel;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

@Component
public class WarnCommand implements SlashCommandHandler {

    private static final Logger log = LoggerFactory.getLogger(WarnCommand.class);

    private final ModerationService moderationService;
    private final AuditService auditService;
    private final DiscordModerationExecutor executor;

    public WarnCommand(ModerationService moderationService, AuditService auditService,
                       DiscordModerationExecutor executor) {
        this.moderationService = moderationService;
        this.auditService = auditService;
        this.executor = executor;
    }

    @Override
    public String getSubcommandName() {
        return "warn";
    }

    @Override
    public SubcommandData getSubcommandData() {
        return new SubcommandData("warn", "Manually warn a user")
            .addOption(OptionType.USER, "user", "User to warn", true)
            .addOption(OptionType.STRING, "reason", "Reason for the warning", true);
    }

    @Override
    public void handle(SlashCommandInteractionEvent event) {
        var member = event.getMember();
        if (member == null || !member.hasPermission(Permission.MODERATE_MEMBERS)) {
            event.replyEmbeds(AlertEmbed.permissionError("MODERATE_MEMBERS")).setEphemeral(true).queue();
            return;
        }
        event.deferReply().queue();
        var targetUser = event.getOption("user").getAsUser();
        var reason = event.getOption("reason").getAsString();
        var guildId = event.getGuild().getId();
        var moderatorId = event.getUser().getId();

        var action = moderationService.takeAction(
            DiscordUtils.toUuid(targetUser.getId()),
            DiscordUtils.toUuid(guildId),
            reason,
            ActionType.WARN,
            SeverityLevel.LOW
        );

        auditService.logModeration(
            DiscordUtils.toUuid(moderatorId),
            DiscordUtils.toUuid(guildId),
            ActionType.WARN.name(),
            SeverityLevel.LOW,
            "manual warn: " + reason
        );

        executor.warn(event.getGuild().getIdLong(), targetUser.getIdLong(), reason, null);

        var embed = AlertEmbed.warnCommand(targetUser.getAsMention(), reason, action.getId().toString());
        event.getHook().sendMessageEmbeds(embed).queue();

        log.info("SLASH warn target={} guild={} moderator={} reason=\"{}\"",
            targetUser.getId(), guildId, moderatorId, reason);
    }
}
