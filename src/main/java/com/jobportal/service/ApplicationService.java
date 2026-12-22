package com.jobportal.service;

import com.jobportal.dto.ApplicationResponse;
import com.jobportal.dto.PageResponse;
import com.jobportal.dto.RecruiterApplicationResponse;
import com.jobportal.entity.Application;
import com.jobportal.entity.ApplicationStatus;
import com.jobportal.entity.Job;
import com.jobportal.entity.User;
import com.jobportal.repository.ApplicationRepository;
import com.jobportal.repository.JobRepository;
import com.jobportal.repository.UserRepository;

import org.springframework.core.io.Resource;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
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
    private final MatchService matchService;

    public ApplicationService(
            ApplicationRepository applicationRepository,
            JobRepository jobRepository,
            UserRepository userRepository,
            FileStorageService fileStorageService,
            MatchService matchService) {

        this.applicationRepository = applicationRepository;
        this.jobRepository = jobRepository;
        this.userRepository = userRepository;
        this.fileStorageService = fileStorageService;
        this.matchService = matchService;
    }

    // ---------------------------------------------------------------- candidate

    @Transactional
    public ApplicationResponse apply(
            Long jobId,
            MultipartFile resume,
            String candidateEmail) {

        User candidate = findUser(candidateEmail);

        // Only active jobs accept applications.
        Job job = jobRepository.findByIdAndActiveTrue(jobId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Job not found"));

        if (applicationRepository.existsByJobAndCandidate(job, candidate)) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "You have already applied to this job");
        }

        // Validate and store the PDF.
        String storedName = fileStorageService.storePdf(resume);

        try {
            Application application = Application.builder()
                    .job(job)
                    .candidate(candidate)
                    .resumePath(storedName)
                    .status(ApplicationStatus.APPLIED)
                    .build();

            // Save the application first.
            Application saved = applicationRepository.save(application);

            // Get the full path of the uploaded resume.
            var resumePath = fileStorageService.getStoredFilePath(storedName);

            // Calculate AI-based resume match score.
            MatchService.MatchResult result =
                    matchService.score(resumePath, job.getDescription());

            // Store the score and explanation.
            saved.setMatchScore(result.score());
            saved.setMatchReason(result.reason());

            // Save the updated application.
            Application finalApplication = applicationRepository.save(saved);

            return ApplicationResponse.from(finalApplication);

        } catch (DataIntegrityViolationException e) {

            // Handle simultaneous duplicate applications.
            fileStorageService.delete(storedName);

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "You have already applied to this job");

        } catch (RuntimeException e) {

            // Remove uploaded file if database operation fails.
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
            int size) {

        Job job = findOwnedJob(jobId, recruiterEmail);

        Pageable pageable = pageable(page, size);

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

    // 404 if job doesn't exist, 403 if it belongs to another recruiter.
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