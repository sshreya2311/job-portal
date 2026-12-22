package com.jobportal.service;

import com.jobportal.dto.ApplicationResponse;
import com.jobportal.entity.Application;
import com.jobportal.entity.ApplicationStatus;
import com.jobportal.entity.Job;
import com.jobportal.entity.User;
import com.jobportal.repository.ApplicationRepository;
import com.jobportal.repository.JobRepository;
import com.jobportal.repository.UserRepository;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

@Service
public class ApplicationService {

    private final ApplicationRepository applicationRepository;
    private final JobRepository jobRepository;
    private final UserRepository userRepository;
    private final FileStorageService fileStorageService;

    public ApplicationService(ApplicationRepository applicationRepository,
                              JobRepository jobRepository,
                              UserRepository userRepository,
                              FileStorageService fileStorageService) {
        this.applicationRepository = applicationRepository;
        this.jobRepository = jobRepository;
        this.userRepository = userRepository;
        this.fileStorageService = fileStorageService;
    }

    @Transactional
    public ApplicationResponse apply(Long jobId, MultipartFile resume, String candidateEmail) {
        User candidate = userRepository.findByEmail(candidateEmail)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "User not found"));

        // only active jobs accept applications
        Job job = jobRepository.findByIdAndActiveTrue(jobId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Job not found"));

        if (applicationRepository.existsByJobAndCandidate(job, candidate)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "You have already applied to this job");
        }

        // validates and writes the PDF; throws 400/413/415 for a bad file
        String storedName = fileStorageService.storePdf(resume);

        try {
            Application application = Application.builder()
                    .job(job)
                    .candidate(candidate)
                    .resumePath(storedName)
                    .status(ApplicationStatus.APPLIED)
                    .build();
            return ApplicationResponse.from(applicationRepository.save(application));
        } catch (DataIntegrityViolationException e) {
            // two simultaneous requests can both pass the exists check; the unique constraint catches the second
            fileStorageService.delete(storedName);
            throw new ResponseStatusException(HttpStatus.CONFLICT, "You have already applied to this job");
        } catch (RuntimeException e) {
            // never leave an orphan file behind when the database write fails
            fileStorageService.delete(storedName);
            throw e;
        }
    }
}
