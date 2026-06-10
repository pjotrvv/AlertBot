package nl.hu.s3.alertbot.detection.data;

import nl.hu.s3.alertbot.detection.domain.ProfanityCheck;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.UUID;

public interface ProfanityCheckRepository extends JpaRepository<ProfanityCheck, UUID> {
}
