package nl.hu.s3.alertbot.discord.application;

import net.dv8tion.jda.api.Permission;
import net.dv8tion.jda.api.events.interaction.command.SlashCommandInteractionEvent;
import net.dv8tion.jda.api.interactions.commands.build.SubcommandData;
import nl.hu.s3.alertbot.common.application.AlertEmbed;
import nl.hu.s3.alertbot.common.application.DiscordUtils;
import nl.hu.s3.alertbot.moderation.application.AllowlistService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

@Component
public class AllowlistListCommand implements SlashCommandHandler {

    private static final Logger log = LoggerFactory.getLogger(AllowlistListCommand.class);

    private final AllowlistService allowlistService;

    public AllowlistListCommand(AllowlistService allowlistService) {
        this.allowlistService = allowlistService;
    }

    @Override
    public String getSubcommandName() {
        return "allowlist-list";
    }

    @Override
    public SubcommandData getSubcommandData() {
        return new SubcommandData("allowlist-list", "List all allowlisted words");
    }

    @Override
    public void handle(SlashCommandInteractionEvent event) {
        var member = event.getMember();
        if (member == null || !member.hasPermission(Permission.MODERATE_MEMBERS)) {
            event.replyEmbeds(AlertEmbed.permissionError("MODERATE_MEMBERS")).setEphemeral(true).queue();
            return;
        }
        event.deferReply().queue();
        var guildId = DiscordUtils.toUuid(event.getGuild().getId());
        var entries = allowlistService.list(guildId);

        if (entries.isEmpty()) {
            event.getHook().sendMessageEmbeds(
                AlertEmbed.success("Allowlist is empty. No words are bypassing AI detection.")
            ).queue();
            return;
        }

        var words = entries.stream()
            .map(e -> "`" + e.getWord() + "`")
            .toList();
        var description = "**Allowlisted Words**\n" + String.join("\n", words) + "\n\n**Total:** " + entries.size();
        event.getHook().sendMessageEmbeds(AlertEmbed.success(description)).queue();
        log.info("ALLOWLIST_LIST_SLASH guild={} count={}", guildId, entries.size());
    }
}
