package nl.hu.s3.alertbot.moderation.application;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.time.Duration;
import java.time.Instant;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

@Service
@Transactional
public class QuietModeService {

    private final ConcurrentHashMap<String, Instant> quietUntil = new ConcurrentHashMap<>();

    public void enable(String guildId, Duration duration) {
        quietUntil.put(guildId, Instant.now().plus(duration));
    }

    public void disable(String guildId) {
        quietUntil.remove(guildId);
    }

    public boolean isQuiet(String guildId) {
        var expiry = quietUntil.get(guildId);
        if (expiry == null) return false;
        if (Instant.now().isAfter(expiry)) {
            quietUntil.remove(guildId);
            return false;
        }
        return true;
    }

    public Optional<Instant> getExpiry(String guildId) {
        return Optional.ofNullable(quietUntil.get(guildId));
    }
}
