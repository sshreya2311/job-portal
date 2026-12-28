package com.jobportal.controller;

import io.swagger.v3.oas.annotations.tags.Tag;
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

import java.util.List;

@Tag(name = "Jobs")
@RestController
@RequestMapping("/api")
public class JobController {

    private final JobService jobService;

    public JobController(JobService jobService) {
        this.jobService = jobService;
    }

    // ---------- public ----------

    /**
     * GET /api/jobs?keyword=intern&location=pune&skill=java&skill=spring&exp=1
     *              &page=0&size=10&sortBy=createdAt&direction=desc
     * All parameters are optional. "skill" can be repeated (all must match) or comma separated.
     */
    @GetMapping("/jobs")
    public PageResponse<JobResponse> search(@RequestParam(required = false) String keyword,
                                            @RequestParam(required = false) String location,
                                            @RequestParam(required = false) List<String> skill,
                                            @RequestParam(required = false) Integer exp,
                                            @RequestParam(defaultValue = "0") int page,
                                            @RequestParam(defaultValue = "10") int size,
                                            @RequestParam(required = false) String sortBy,
                                            @RequestParam(defaultValue = "desc") String direction) {
        return jobService.search(keyword, location, skill, exp, page, size, sortBy, direction);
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
