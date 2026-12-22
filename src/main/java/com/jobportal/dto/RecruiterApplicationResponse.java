package com.jobportal.dto;

import com.jobportal.entity.Application;
import com.jobportal.entity.ApplicationStatus;

import java.time.LocalDateTime;

/** What a recruiter sees about an application: the candidate, not the job. */
public record RecruiterApplicationResponse(
        Long id,
        String candidateName,
        String candidateEmail,
        ApplicationStatus status,
        Integer matchScore,
        LocalDateTime appliedAt) {

    public static RecruiterApplicationResponse from(Application a) {
        return new RecruiterApplicationResponse(
                a.getId(),
                a.getCandidate().getName(),
                a.getCandidate().getEmail(),
                a.getStatus(),
                a.getMatchScore(),
                a.getAppliedAt());
    }
}
