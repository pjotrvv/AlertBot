package nl.hu.s3.alertbot.feedback.application;

import nl.hu.s3.alertbot.feedback.data.FeedbackRepository;
import nl.hu.s3.alertbot.feedback.domain.Feedback;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.UUID;

@Service
@Transactional
public class FeedbackService {

    private final FeedbackRepository repository;

    public FeedbackService(FeedbackRepository repository) {
        this.repository = repository;
    }

    public Feedback submit(UUID userId, UUID guildId, String message) {
        var feedback = new Feedback(userId, guildId, message);
        return repository.save(feedback);
    }
}
