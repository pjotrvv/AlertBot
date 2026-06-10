package nl.hu.s3.alertbot.detection.data;

import nl.hu.s3.alertbot.detection.domain.ProfanityCheck;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.UUID;

public interface ProfanityCheckRepository extends JpaRepository<ProfanityCheck, UUID> {
    java.util.List<ProfanityCheck> findByTargetUserId(java.util.UUID targetUserId);
    void deleteByTargetUserId(java.util.UUID targetUserId);
}
