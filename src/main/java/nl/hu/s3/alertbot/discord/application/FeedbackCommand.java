package nl.hu.s3.alertbot.discord.application;

import net.dv8tion.jda.api.events.interaction.command.SlashCommandInteractionEvent;
import net.dv8tion.jda.api.interactions.commands.OptionType;
import net.dv8tion.jda.api.interactions.commands.build.SubcommandData;
import nl.hu.s3.alertbot.common.application.AlertEmbed;
import nl.hu.s3.alertbot.common.application.DiscordUtils;
import nl.hu.s3.alertbot.feedback.application.FeedbackService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

@Component
public class FeedbackCommand implements SlashCommandHandler {

    private static final Logger log = LoggerFactory.getLogger(FeedbackCommand.class);

    private final FeedbackService feedbackService;

    public FeedbackCommand(FeedbackService feedbackService) {
        this.feedbackService = feedbackService;
    }

    @Override
    public String getSubcommandName() {
        return "feedback";
    }

    @Override
    public SubcommandData getSubcommandData() {
        return new SubcommandData("feedback", "Send feedback or suggestions to the bot developers")
            .addOption(OptionType.STRING, "message", "Your feedback (max 2000 characters)", true);
    }

    @Override
    public void handle(SlashCommandInteractionEvent event) {
        event.deferReply(true).queue();
        var userId = DiscordUtils.toUuid(event.getUser().getId());
        var guildId = DiscordUtils.toUuid(event.getGuild().getId());
        var message = event.getOption("message").getAsString();

        if (message.length() > 2000) {
            event.getHook().sendMessageEmbeds(
                AlertEmbed.error("Feedback must be under 2000 characters.")
            ).queue();
            return;
        }

        var feedback = feedbackService.submit(userId, guildId, message);
        event.getHook().sendMessageEmbeds(
            AlertEmbed.success("Thank you for your feedback! (ID: `%s`)".formatted(feedback.getId()))
        ).queue();
        log.info("FEEDBACK user={} guild={} id={}", userId, guildId, feedback.getId());
    }
}
