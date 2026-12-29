package com.jobportal.service;

import com.jobportal.dto.ApplicationResponse;
import com.jobportal.dto.PageResponse;
import com.jobportal.dto.RecruiterApplicationResponse;
import com.jobportal.entity.Application;
import com.jobportal.entity.ApplicationStatus;
import com.jobportal.entity.Job;
import com.jobportal.entity.User;
import com.jobportal.event.ApplicationSubmittedEvent;
import com.jobportal.repository.ApplicationRepository;
import com.jobportal.repository.JobRepository;
import com.jobportal.repository.UserRepository;

import org.springframework.context.ApplicationEventPublisher;
import org.springframework.core.io.Resource;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

@Service
public class ApplicationService {

    private static final int MAX_PAGE_SIZE = 50;

    private final ApplicationRepository applicationRepository;
    private final JobRepository jobRepository;
    private final UserRepository userRepository;
    private final FileStorageService fileStorageService;
    private final ApplicationEventPublisher eventPublisher;
    private final TransactionTemplate transactionTemplate;

    public ApplicationService(
            ApplicationRepository applicationRepository,
            JobRepository jobRepository,
            UserRepository userRepository,
            FileStorageService fileStorageService,
            ApplicationEventPublisher eventPublisher,
            PlatformTransactionManager transactionManager) {

        this.applicationRepository = applicationRepository;
        this.jobRepository = jobRepository;
        this.userRepository = userRepository;
        this.fileStorageService = fileStorageService;
        this.eventPublisher = eventPublisher;
        this.transactionTemplate = new TransactionTemplate(transactionManager);
    }

    // ---------------------------------------------------------------- candidate

    public ApplicationResponse apply(
            Long jobId,
            MultipartFile resume,
            String candidateEmail) {

        String storedName = fileStorageService.storePdf(resume);

        // Scoring starts only after this transaction commits (see ScoringListener).
        try {
            return transactionTemplate.execute(status -> {

                User candidate = findUser(candidateEmail);

                Job job = jobRepository.findByIdAndActiveTrue(jobId)
                        .orElseThrow(() -> new ResponseStatusException(
                                HttpStatus.NOT_FOUND, "Job not found"));

                if (applicationRepository.existsByJobAndCandidate(job, candidate)) {
                    throw new ResponseStatusException(
                            HttpStatus.CONFLICT,
                            "You have already applied to this job");
                }

                Application application = Application.builder()
                        .job(job)
                        .candidate(candidate)
                        .resumePath(storedName)
                        .status(ApplicationStatus.APPLIED)
                        .build();

                Application saved = applicationRepository.save(application);

                eventPublisher.publishEvent(new ApplicationSubmittedEvent(saved.getId()));

                return ApplicationResponse.from(saved);
            });

        } catch (DataIntegrityViolationException e) {

            fileStorageService.delete(storedName);

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "You have already applied to this job");

        } catch (RuntimeException e) {

            fileStorageService.delete(storedName);
            throw e;
        }
    }

    @Transactional(readOnly = true)
    public PageResponse<ApplicationResponse> listMine(
            String candidateEmail,
            int page,
            int size) {

        User candidate = findUser(candidateEmail);

        Page<Application> result =
                applicationRepository.findByCandidate(
                        candidate, pageable(page, size));

        return PageResponse.from(result.map(ApplicationResponse::from));
    }

    // ---------------------------------------------------------------- recruiter

    @Transactional(readOnly = true)
    public PageResponse<RecruiterApplicationResponse> listForJob(
            Long jobId,
            ApplicationStatus status,
            String recruiterEmail,
            int page,
            int size,
            String sortBy) {

        Job job = findOwnedJob(jobId, recruiterEmail);

        Pageable pageable = applicantPageable(page, size, sortBy);

        Page<Application> result = (status == null)
                ? applicationRepository.findByJob(job, pageable)
                : applicationRepository.findByJobAndStatus(
                job, status, pageable);

        return PageResponse.from(
                result.map(RecruiterApplicationResponse::from));
    }

    @Transactional
    public RecruiterApplicationResponse updateStatus(
            Long applicationId,
            ApplicationStatus next,
            String recruiterEmail) {

        Application application = findApplication(applicationId);

        if (!application.getJob().getPostedBy().getEmail()
                .equals(recruiterEmail)) {

            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "You can only manage applications for your own jobs");
        }

        if (!application.getStatus().canTransitionTo(next)) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Cannot change status from "
                            + application.getStatus() + " to " + next);
        }

        application.setStatus(next);

        return RecruiterApplicationResponse.from(
                applicationRepository.save(application));
    }

    // ---------------------------------------------------------------- both

    /**
     * The candidate who applied and the recruiter who owns the job
     * may download the resume. Nobody else.
     */
    @Transactional(readOnly = true)
    public Resource getResume(
            Long applicationId,
            String requesterEmail) {

        Application application = findApplication(applicationId);

        boolean isCandidate =
                application.getCandidate().getEmail()
                        .equals(requesterEmail);

        boolean isJobOwner =
                application.getJob().getPostedBy().getEmail()
                        .equals(requesterEmail);

        if (!isCandidate && !isJobOwner) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "You cannot access this resume");
        }

        return fileStorageService.load(application.getResumePath());
    }

    // ---------------------------------------------------------------- helpers

    private User findUser(String email) {
        return userRepository.findByEmail(email)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.UNAUTHORIZED,
                        "User not found"));
    }

    private Application findApplication(Long id) {
        return applicationRepository.findDetailedById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Application not found"));
    }

    private Job findOwnedJob(Long jobId, String recruiterEmail) {

        Job job = jobRepository.findDetailedById(jobId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Job not found"));

        if (!job.getPostedBy().getEmail().equals(recruiterEmail)) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "You can only view applications for your own jobs");
        }

        return job;
    }

    // Only known values are accepted; a raw client string never reaches Sort.
    private Pageable applicantPageable(int page, int size, String sortBy) {
        Pageable newestFirst = pageable(page, size);

        return switch (sortBy) {
            case "appliedAt" -> newestFirst;
            // highest score first; MySQL puts unscored (NULL) rows last in descending order
            case "matchScore" -> PageRequest.of(
                    newestFirst.getPageNumber(),
                    newestFirst.getPageSize(),
                    Sort.by(Sort.Direction.DESC, "matchScore").and(newestFirst.getSort()));
            default -> throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "sortBy must be appliedAt or matchScore");
        };
    }

    private Pageable pageable(int page, int size) {

        int safePage = Math.max(page, 0);
        int safeSize = Math.min(Math.max(size, 1), MAX_PAGE_SIZE);

        return PageRequest.of(
                safePage,
                safeSize,
                Sort.by(Sort.Direction.DESC, "appliedAt")
                        .and(Sort.by(Sort.Direction.DESC, "id")));
    }
}
