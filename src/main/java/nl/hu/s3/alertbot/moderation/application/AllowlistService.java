package nl.hu.s3.alertbot.moderation.application;

import nl.hu.s3.alertbot.moderation.data.AllowlistRepository;
import nl.hu.s3.alertbot.moderation.domain.AllowlistEntry;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Service
@Transactional(readOnly = true)
public class AllowlistService {

    private static final Logger log = LoggerFactory.getLogger(AllowlistService.class);

    private final AllowlistRepository repository;

    public AllowlistService(AllowlistRepository repository) {
        this.repository = repository;
    }

    @Transactional
    public AllowlistEntry add(UUID guildId, String word) {
        var normalised = word.toLowerCase().trim();
        if (repository.existsByGuildIdAndWord(guildId, normalised)) {
            throw new IllegalArgumentException("Word already in allowlist: " + word);
        }
        var entry = new AllowlistEntry(guildId, normalised);
        var saved = repository.save(entry);
        log.info("ALLOWLIST_ADD guild={} word=\"{}\" id={}", guildId, normalised, saved.getId());
        return saved;
    }

    @Transactional
    public void remove(UUID guildId, String word) {
        var normalised = word.toLowerCase().trim();
        repository.deleteByGuildIdAndWord(guildId, normalised);
        log.info("ALLOWLIST_REMOVE guild={} word=\"{}\"", guildId, normalised);
    }

    public List<AllowlistEntry> list(UUID guildId) {
        return repository.findByGuildId(guildId);
    }

    public Optional<AllowlistEntry> findByGuildIdAndWord(UUID guildId, String word) {
        return repository.findByGuildIdAndWord(guildId, word.toLowerCase().trim());
    }

    public boolean contains(UUID guildId, String word) {
        return repository.existsByGuildIdAndWord(guildId, word.toLowerCase().trim());
    }

    public boolean containsAny(UUID guildId, String text) {
        if (text == null || text.isBlank()) return false;
        var lower = text.toLowerCase();
        var words = repository.findByGuildId(guildId);
        for (var entry : words) {
            if (lower.contains(entry.getWord())) return true;
        }
        return false;
    }
}
