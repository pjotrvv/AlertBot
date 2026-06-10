package nl.hu.s3.alertbot.moderation.data;

import nl.hu.s3.alertbot.moderation.domain.AllowlistEntry;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface AllowlistRepository extends JpaRepository<AllowlistEntry, UUID> {
    List<AllowlistEntry> findByGuildId(UUID guildId);
    Optional<AllowlistEntry> findByGuildIdAndWord(UUID guildId, String word);
    void deleteByGuildIdAndWord(UUID guildId, String word);
    boolean existsByGuildIdAndWord(UUID guildId, String word);
}
