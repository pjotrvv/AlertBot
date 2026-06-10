package nl.hu.s3.alertbot.feedback.data;

import nl.hu.s3.alertbot.feedback.domain.Feedback;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.UUID;

public interface FeedbackRepository extends JpaRepository<Feedback, UUID> {
}
