package nl.hu.s3.alertbot.discord.application;

import net.dv8tion.jda.api.events.interaction.command.SlashCommandInteractionEvent;
import net.dv8tion.jda.api.interactions.commands.build.SubcommandData;
import nl.hu.s3.alertbot.audit.data.AuditLogRepository;
import nl.hu.s3.alertbot.common.application.AlertEmbed;
import nl.hu.s3.alertbot.detection.data.ProfanityCheckRepository;
import nl.hu.s3.alertbot.moderation.data.ModerationActionRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@ConditionalOnProperty(name = "app.debug", havingValue = "true")
public class DebugCommand implements SlashCommandHandler {

    private static final Logger log = LoggerFactory.getLogger(DebugCommand.class);

    private final ProfanityCheckRepository profanityCheckRepository;
    private final AuditLogRepository auditLogRepository;
    private final ModerationActionRepository moderationActionRepository;

    public DebugCommand(ProfanityCheckRepository profanityCheckRepository,
                        AuditLogRepository auditLogRepository,
                        ModerationActionRepository moderationActionRepository) {
        this.profanityCheckRepository = profanityCheckRepository;
        this.auditLogRepository = auditLogRepository;
        this.moderationActionRepository = moderationActionRepository;
    }

    @Override
    public String getSubcommandName() {
        return "debug";
    }

    @Override
    public SubcommandData getSubcommandData() {
        return new SubcommandData("debug", "Clear all database records (debug only)");
    }

    @Override
    @Transactional
    public void handle(SlashCommandInteractionEvent event) {
        event.deferReply().queue();

        var profanityCount = profanityCheckRepository.count();
        var auditCount = auditLogRepository.count();
        var modActionCount = moderationActionRepository.count();

        profanityCheckRepository.deleteAll();
        auditLogRepository.deleteAll();
        moderationActionRepository.deleteAll();

        log.warn("DEBUG: Database cleared by moderator={} guild={} (profanity={}, audit={}, mod_actions={})",
            event.getUser().getId(), event.getGuild().getId(),
            profanityCount, auditCount, modActionCount);

        event.getHook().sendMessageEmbeds(AlertEmbed.success(
            "Database cleared. Deleted %d profanity checks, %d audit logs, %d moderation actions."
                .formatted(profanityCount, auditCount, modActionCount)))
            .queue();
    }
}
