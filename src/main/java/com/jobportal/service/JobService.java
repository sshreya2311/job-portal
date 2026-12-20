package com.jobportal.service;

import com.jobportal.dto.JobRequest;
import com.jobportal.dto.JobResponse;
import com.jobportal.dto.PageResponse;
import com.jobportal.entity.Job;
import com.jobportal.entity.User;
import com.jobportal.repository.JobRepository;
import com.jobportal.repository.UserRepository;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class JobService {

    private static final int MAX_PAGE_SIZE = 50;

    private final JobRepository jobRepository;
    private final UserRepository userRepository;

    public JobService(JobRepository jobRepository, UserRepository userRepository) {
        this.jobRepository = jobRepository;
        this.userRepository = userRepository;
    }

    @Transactional
    public JobResponse create(JobRequest request, String recruiterEmail) {
        User recruiter = userRepository.findByEmail(recruiterEmail)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "User not found"));

        Job job = Job.builder()
                .title(request.getTitle().trim())
                .description(request.getDescription().trim())
                .company(request.getCompany().trim())
                .location(request.getLocation().trim())
                .skills(request.getSkills().trim())
                .minExperience(request.getMinExperience())
                .active(true)
                .postedBy(recruiter)
                .build();

        return JobResponse.from(jobRepository.save(job));
    }

    @Transactional
    public JobResponse update(Long id, JobRequest request, String recruiterEmail) {
        Job job = findOwnedJob(id, recruiterEmail);

        job.setTitle(request.getTitle().trim());
        job.setDescription(request.getDescription().trim());
        job.setCompany(request.getCompany().trim());
        job.setLocation(request.getLocation().trim());
        job.setSkills(request.getSkills().trim());
        job.setMinExperience(request.getMinExperience());

        return JobResponse.from(jobRepository.save(job));
    }

    /**
     * Soft delete: the job is marked inactive instead of being removed. A hard delete would either
     * fail (applications reference the job) or destroy candidates' application history.
     */
    @Transactional
    public void delete(Long id, String recruiterEmail) {
        Job job = findOwnedJob(id, recruiterEmail);
        job.setActive(false);
        jobRepository.save(job);
    }

    @Transactional(readOnly = true)
    public PageResponse<JobResponse> listActive(int page, int size) {
        return PageResponse.from(jobRepository.findByActiveTrue(pageable(page, size)).map(JobResponse::from));
    }

    @Transactional(readOnly = true)
    public JobResponse getActive(Long id) {
        Job job = jobRepository.findByIdAndActiveTrue(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Job not found"));
        return JobResponse.from(job);
    }

    @Transactional(readOnly = true)
    public PageResponse<JobResponse> listMine(String recruiterEmail, int page, int size) {
        User recruiter = userRepository.findByEmail(recruiterEmail)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "User not found"));
        return PageResponse.from(jobRepository.findByPostedBy(recruiter, pageable(page, size)).map(JobResponse::from));
    }

    // 404 if the job doesn't exist, 403 if it exists but belongs to another recruiter
    private Job findOwnedJob(Long id, String recruiterEmail) {
        Job job = jobRepository.findDetailedById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Job not found"));
        if (!job.getPostedBy().getEmail().equals(recruiterEmail)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "You can only modify your own jobs");
        }
        return job;
    }

    private Pageable pageable(int page, int size) {
        int safePage = Math.max(page, 0);
        int safeSize = Math.min(Math.max(size, 1), MAX_PAGE_SIZE);
        return PageRequest.of(safePage, safeSize, Sort.by(Sort.Direction.DESC, "createdAt"));
    }
}
