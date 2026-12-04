package com.jobconnect.jobs.dto;

import jakarta.validation.constraints.*;
import java.time.Instant;
import java.util.List;

public record JobPostingRequest(
        @NotBlank @Size(max = 200) String title,
        @NotBlank @Size(max = 100) String location,
        @NotBlank @Size(max = 60) String employmentType,
        @PositiveOrZero Long salaryMin,
        @PositiveOrZero Long salaryMax,
        @PositiveOrZero int experienceYears,
        @NotBlank String description,
        @NotBlank String requirements,
        @NotBlank String benefits,
        boolean published,
        Instant expiresAt,
        @NotNull @Size(max = 20) List<@NotBlank @Size(max = 80) String> skills) {}
