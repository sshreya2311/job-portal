package com.jobportal.controller;

import com.jobportal.dto.JobRequest;
import com.jobportal.dto.JobResponse;
import com.jobportal.dto.PageResponse;
import com.jobportal.service.JobService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api")
public class JobController {

    private final JobService jobService;

    public JobController(JobService jobService) {
        this.jobService = jobService;
    }

    // ---------- public ----------

    @GetMapping("/jobs")
    public PageResponse<JobResponse> list(@RequestParam(defaultValue = "0") int page,
                                          @RequestParam(defaultValue = "10") int size) {
        return jobService.listActive(page, size);
    }

    @GetMapping("/jobs/{id}")
    public JobResponse get(@PathVariable Long id) {
        return jobService.getActive(id);
    }

    // ---------- recruiter only ----------

    @PostMapping("/jobs")
    @PreAuthorize("hasRole('RECRUITER')")
    public ResponseEntity<JobResponse> create(@Valid @RequestBody JobRequest request, Authentication auth) {
        return ResponseEntity.status(HttpStatus.CREATED).body(jobService.create(request, auth.getName()));
    }

    @PutMapping("/jobs/{id}")
    @PreAuthorize("hasRole('RECRUITER')")
    public JobResponse update(@PathVariable Long id, @Valid @RequestBody JobRequest request, Authentication auth) {
        return jobService.update(id, request, auth.getName());
    }

    @DeleteMapping("/jobs/{id}")
    @PreAuthorize("hasRole('RECRUITER')")
    public ResponseEntity<Void> delete(@PathVariable Long id, Authentication auth) {
        jobService.delete(id, auth.getName());
        return ResponseEntity.noContent().build();
    }

    // The recruiter's own postings, including inactive ones (secured by /api/recruiter/** in SecurityConfig)
    @GetMapping("/recruiter/jobs")
    public PageResponse<JobResponse> mine(@RequestParam(defaultValue = "0") int page,
                                          @RequestParam(defaultValue = "10") int size,
                                          Authentication auth) {
        return jobService.listMine(auth.getName(), page, size);
    }
}
