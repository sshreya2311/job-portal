package com.jobportal.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class JobRequest {

    @NotBlank(message = "Title is required")
    @Size(max = 255, message = "Title must be at most 255 characters")
    private String title;

    @NotBlank(message = "Description is required")
    @Size(max = 4000, message = "Description must be at most 4000 characters")
    private String description;

    @NotBlank(message = "Company is required")
    @Size(max = 255)
    private String company;

    @NotBlank(message = "Location is required")
    @Size(max = 255)
    private String location;

    // comma separated, e.g. "java,spring,mysql"
    @NotBlank(message = "Skills are required")
    @Size(max = 255)
    private String skills;

    @NotNull(message = "Minimum experience is required")
    @Min(value = 0, message = "Experience cannot be negative")
    @Max(value = 50, message = "Experience looks too high")
    private Integer minExperience;
}
