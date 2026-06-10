package nl.hu.s3.alertbot.discord.application;

import net.dv8tion.jda.api.Permission;
import net.dv8tion.jda.api.events.interaction.command.SlashCommandInteractionEvent;
import net.dv8tion.jda.api.interactions.commands.OptionType;
import net.dv8tion.jda.api.interactions.commands.build.SubcommandData;
import nl.hu.s3.alertbot.common.application.AlertEmbed;
import nl.hu.s3.alertbot.common.application.DiscordUtils;
import nl.hu.s3.alertbot.moderation.application.AllowlistService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

@Component
public class AllowlistRemoveCommand implements SlashCommandHandler {

    private static final Logger log = LoggerFactory.getLogger(AllowlistRemoveCommand.class);

    private final AllowlistService allowlistService;

    public AllowlistRemoveCommand(AllowlistService allowlistService) {
        this.allowlistService = allowlistService;
    }

    @Override
    public String getSubcommandName() {
        return "allowlist-remove";
    }

    @Override
    public SubcommandData getSubcommandData() {
        return new SubcommandData("allowlist-remove", "Remove a word from the allowlist")
            .addOption(OptionType.STRING, "word", "Word to remove", true);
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
        var word = event.getOption("word").getAsString();

        allowlistService.remove(guildId, word);
        event.getHook().sendMessageEmbeds(
            AlertEmbed.success("`%s` removed from the allowlist.".formatted(word))
        ).queue();
        log.info("ALLOWLIST_REMOVE_SLASH guild={} word=\"{}\"", guildId, word);
    }
}
