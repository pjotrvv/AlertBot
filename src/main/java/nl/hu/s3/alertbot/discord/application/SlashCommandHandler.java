package nl.hu.s3.alertbot.discord.application;

import net.dv8tion.jda.api.events.interaction.command.SlashCommandInteractionEvent;
import net.dv8tion.jda.api.interactions.commands.build.SubcommandData;

public interface SlashCommandHandler {

    String getSubcommandName();
    SubcommandData getSubcommandData();
    void handle(SlashCommandInteractionEvent event);
}
