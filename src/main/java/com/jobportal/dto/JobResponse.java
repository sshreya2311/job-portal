package com.jobportal.dto;

import com.jobportal.entity.Job;

import java.time.LocalDateTime;

public record JobResponse(
        Long id,
        String title,
        String description,
        String company,
        String location,
        String skills,
        Integer minExperience,
        boolean active,
        LocalDateTime createdAt,
        String postedBy) {

    // Entities are never returned directly: this keeps lazy relations and internal fields out of the API
    public static JobResponse from(Job job) {
        return new JobResponse(
                job.getId(),
                job.getTitle(),
                job.getDescription(),
                job.getCompany(),
                job.getLocation(),
                job.getSkills(),
                job.getMinExperience(),
                job.isActive(),
                job.getCreatedAt(),
                job.getPostedBy().getName());
    }
}
