package com.jobportal.service;

import com.jobportal.entity.Application;
import com.jobportal.entity.ScoreStatus;
import com.jobportal.event.ApplicationSubmittedEvent;
import com.jobportal.repository.ApplicationRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

/** Scores a resume in the background, only after the application has been committed. */
@Component
public class ScoringListener {

    private static final Logger log = LoggerFactory.getLogger(ScoringListener.class);

    private final ApplicationRepository applicationRepository;
    private final FileStorageService fileStorageService;
    private final MatchService matchService;

    public ScoringListener(ApplicationRepository applicationRepository,
                           FileStorageService fileStorageService,
                           MatchService matchService) {
        this.applicationRepository = applicationRepository;
        this.fileStorageService = fileStorageService;
        this.matchService = matchService;
    }

    @Async
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onSubmitted(ApplicationSubmittedEvent event) {
        Long id = event.applicationId();
        try {
            Application application = applicationRepository.findDetailedById(id).orElseThrow();

            MatchService.MatchResult result = matchService.score(
                    fileStorageService.getStoredFilePath(application.getResumePath()),
                    application.getJob().getDescription());

            ScoreStatus status = result.score() == null ? ScoreStatus.FAILED : ScoreStatus.DONE;
            applicationRepository.updateScore(id, result.score(), result.reason(), status);

        } catch (Exception e) {
            log.error("Background scoring failed for application {}", id, e);
            applicationRepository.updateScore(id, null, "Score not available", ScoreStatus.FAILED);
        }
    }
}
