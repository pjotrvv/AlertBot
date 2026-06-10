package nl.hu.s3.alertbot.discord.application;

import net.dv8tion.jda.api.JDA;
import net.dv8tion.jda.api.entities.MessageEmbed;
import net.dv8tion.jda.api.entities.channel.concrete.TextChannel;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

@Component
public class LogChannelService {

    private static final Logger log = LoggerFactory.getLogger(LogChannelService.class);

    private final ConcurrentHashMap<String, Long> channelMap = new ConcurrentHashMap<>();
    private final JDA jda;

    public LogChannelService(Optional<JDA> jda) {
        this.jda = jda.orElse(null);
    }

    public void setChannel(String guildId, long channelId) {
        channelMap.put(guildId, channelId);
    }

    public void removeChannel(String guildId) {
        channelMap.remove(guildId);
    }

    public Optional<Long> getChannelId(String guildId) {
        return Optional.ofNullable(channelMap.get(guildId));
    }

    public void log(String guildId, String message) {
        getChannel(guildId).ifPresent(channel ->
            channel.sendMessage(message).queue(null,
                e -> log.warn("Failed to send log to channel: {}", e.getMessage())));
    }

    public void logEmbed(String guildId, MessageEmbed embed) {
        getChannel(guildId).ifPresent(channel ->
            channel.sendMessageEmbeds(embed).queue(null,
                e -> log.warn("Failed to send embed log to channel: {}", e.getMessage())));
    }

    private Optional<TextChannel> getChannel(String guildId) {
        var channelId = channelMap.get(guildId);
        if (channelId == null) {
            log.debug("No log channel configured for guild {}", guildId);
            return Optional.empty();
        }
        if (jda == null) return Optional.empty();
        var channel = jda.getTextChannelById(channelId);
        if (channel == null) {
            log.warn("Log channel {} not found for guild {}", channelId, guildId);
            channelMap.remove(guildId);
        }
        return Optional.ofNullable(channel);
    }
}
