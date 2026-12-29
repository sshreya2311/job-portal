package com.jobportal.dto;

import com.jobportal.entity.Application;
import com.jobportal.entity.ApplicationStatus;
import com.jobportal.entity.ScoreStatus;

import java.time.LocalDateTime;

public record ApplicationResponse(
        Long id,
        Long jobId,
        String jobTitle,
        String company,
        ApplicationStatus status,
        Integer matchScore,
        String matchReason,
        ScoreStatus scoreStatus,
        LocalDateTime appliedAt) {

    // resumePath is deliberately not exposed
    public static ApplicationResponse from(Application a) {
        return new ApplicationResponse(
                a.getId(),
                a.getJob().getId(),
                a.getJob().getTitle(),
                a.getJob().getCompany(),
                a.getStatus(),
                a.getMatchScore(),
                a.getMatchReason(),
                a.getScoreStatus(),
                a.getAppliedAt());
    }
}