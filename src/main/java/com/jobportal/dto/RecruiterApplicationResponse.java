package com.jobportal.dto;

import com.jobportal.entity.Application;
import com.jobportal.entity.ApplicationStatus;
import com.jobportal.entity.ScoreStatus;

import java.time.LocalDateTime;

/**
 * What a recruiter sees about an application:
 * the candidate and AI matching information.
 */
public record RecruiterApplicationResponse(
        Long id,
        String candidateName,
        String candidateEmail,
        ApplicationStatus status,
        Integer matchScore,
        String matchReason,
        ScoreStatus scoreStatus,
        LocalDateTime appliedAt) {

    public static RecruiterApplicationResponse from(Application a) {
        return new RecruiterApplicationResponse(
                a.getId(),
                a.getCandidate().getName(),
                a.getCandidate().getEmail(),
                a.getStatus(),
                a.getMatchScore(),
                a.getMatchReason(),
                a.getScoreStatus(),
                a.getAppliedAt());
    }
}
