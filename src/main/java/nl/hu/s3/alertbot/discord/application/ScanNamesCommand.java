package nl.hu.s3.alertbot.discord.application;

import net.dv8tion.jda.api.Permission;
import net.dv8tion.jda.api.events.interaction.command.SlashCommandInteractionEvent;
import net.dv8tion.jda.api.interactions.commands.build.SubcommandData;
import nl.hu.s3.alertbot.common.application.AlertEmbed;
import nl.hu.s3.alertbot.common.application.DiscordUtils;
import nl.hu.s3.alertbot.detection.application.MessageBatcher;
import nl.hu.s3.alertbot.detection.domain.ContentType;
import nl.hu.s3.alertbot.detection.domain.ProfanityCheck;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;

@Component
public class ScanNamesCommand implements SlashCommandHandler {

    private static final Logger log = LoggerFactory.getLogger(ScanNamesCommand.class);

    private final MessageBatcher messageBatcher;

    public ScanNamesCommand(MessageBatcher messageBatcher) {
        this.messageBatcher = messageBatcher;
    }

    @Override
    public String getSubcommandName() {
        return "scan-names";
    }

    @Override
    public SubcommandData getSubcommandData() {
        return new SubcommandData("scan-names", "Scan all usernames and nicknames for profanity");
    }

    @Override
    public void handle(SlashCommandInteractionEvent event) {
        var member = event.getMember();
        if (member == null || !member.hasPermission(Permission.MODERATE_MEMBERS)) {
            event.replyEmbeds(AlertEmbed.permissionError("MODERATE_MEMBERS")).setEphemeral(true).queue();
            return;
        }
        event.deferReply().queue();
        var guild = event.getGuild();
        var guildId = guild.getId();
        var members = guild.getMembers();

        var futures = new ArrayList<CompletableFuture<ProfanityCheck>>();
        var scanned = 0;

        for (var m : members) {
            if (m.getUser().isBot()) continue;
            var userId = m.getId();
            var userUuid = DiscordUtils.toUuid(userId);
            var guildUuid = DiscordUtils.toUuid(guildId);

            futures.add(messageBatcher.submit(userUuid, guildUuid, m.getUser().getName(), ContentType.USERNAME));
            scanned++;

            var nickname = m.getNickname();
            if (nickname != null && !nickname.equals(m.getUser().getName())) {
                futures.add(messageBatcher.submit(userUuid, guildUuid, nickname, ContentType.NICKNAME));
                scanned++;
            }
        }

        var totalScanned = scanned;
        CompletableFuture.allOf(futures.toArray(CompletableFuture[]::new))
            .thenApply(v -> futures.stream()
                .map(f -> f.getNow(null))
                .filter(c -> c != null && c.getResult() != null && c.getResult().isProfane())
                .toList())
            .thenAccept(flagged -> {
                var details = flagged.isEmpty() ? "All names are clean."
                    : formatFlaggedDetails(flagged);

                var embed = flagged.isEmpty()
                    ? AlertEmbed.success("Name scan complete: **%d** scanned, **0** flagged.".formatted(totalScanned))
                    : AlertEmbed.error("Name scan complete: **%d** scanned, **%d** flagged.\n\n%s"
                        .formatted(totalScanned, flagged.size(), details));

                event.getHook().sendMessageEmbeds(embed).queue();
                log.info("SCAN_NAMES guild={} scanned={} flagged={}", guildId, totalScanned, flagged.size());
            })
            .exceptionally(ex -> {
                log.error("Name scan failed: {}", ex.getMessage());
                event.getHook().sendMessageEmbeds(AlertEmbed.error("Name scan failed: " + ex.getMessage()))
                    .queue();
                return null;
            });
    }

    private static String formatFlaggedDetails(List<ProfanityCheck> flagged) {
        var sb = new StringBuilder();
        var limit = Math.min(flagged.size(), 10);
        for (int i = 0; i < limit; i++) {
            var fc = flagged.get(i);
            var type = fc.getContentType() == ContentType.USERNAME ? "user" : "nick";
            sb.append("`%s` [%s] score=%.2f\n".formatted(
                fc.getContent(), type, fc.getResult().getToxicityScore()));
        }
        if (flagged.size() > 10) {
            sb.append("... and %d more".formatted(flagged.size() - 10));
        }
        return sb.toString();
    }
}
