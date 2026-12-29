package com.jobportal.controller;

import io.swagger.v3.oas.annotations.tags.Tag;
import com.jobportal.dto.ApplicationResponse;
import com.jobportal.dto.PageResponse;
import com.jobportal.dto.RecruiterApplicationResponse;
import com.jobportal.dto.StatusUpdateRequest;
import com.jobportal.entity.ApplicationStatus;
import com.jobportal.service.ApplicationService;
import jakarta.validation.Valid;
import org.springframework.core.io.Resource;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

@Tag(name = "Applications")
@RestController
@RequestMapping("/api")
public class ApplicationController {

    private final ApplicationService applicationService;

    public ApplicationController(ApplicationService applicationService) {
        this.applicationService = applicationService;
    }

    // ---------- candidate ----------

    // multipart/form-data with a file part named "resume"
    @PostMapping(value = "/jobs/{id}/apply", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @PreAuthorize("hasRole('CANDIDATE')")
    public ResponseEntity<ApplicationResponse> apply(@PathVariable Long id,
                                                     @RequestParam("resume") MultipartFile resume,
                                                     Authentication auth) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(applicationService.apply(id, resume, auth.getName()));
    }

    @GetMapping("/applications/me")
    @PreAuthorize("hasRole('CANDIDATE')")
    public PageResponse<ApplicationResponse> myApplications(@RequestParam(defaultValue = "0") int page,
                                                            @RequestParam(defaultValue = "10") int size,
                                                            Authentication auth) {
        return applicationService.listMine(auth.getName(), page, size);
    }

    // ---------- recruiter ----------

    // GET /api/jobs/{id}/applications?status=APPLIED&sortBy=matchScore&page=0&size=10
    @GetMapping("/jobs/{id}/applications")
    @PreAuthorize("hasRole('RECRUITER')")
    public PageResponse<RecruiterApplicationResponse> applicationsForJob(
            @PathVariable Long id,
            @RequestParam(required = false) ApplicationStatus status,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(defaultValue = "appliedAt") String sortBy,
            Authentication auth) {
        return applicationService.listForJob(id, status, auth.getName(), page, size, sortBy);
    }

    @PatchMapping("/applications/{id}/status")
    @PreAuthorize("hasRole('RECRUITER')")
    public RecruiterApplicationResponse updateStatus(@PathVariable Long id,
                                                     @Valid @RequestBody StatusUpdateRequest request,
                                                     Authentication auth) {
        return applicationService.updateStatus(id, request.getStatus(), auth.getName());
    }

    // ---------- candidate (own) or recruiter (job owner) ----------

    @GetMapping("/applications/{id}/resume")
    public ResponseEntity<Resource> downloadResume(@PathVariable Long id, Authentication auth) {
        Resource resume = applicationService.getResume(id, auth.getName());
        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_PDF)
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        ContentDisposition.attachment().filename("resume-" + id + ".pdf").build().toString())
                .body(resume);
    }
}
