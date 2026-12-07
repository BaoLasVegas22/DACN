package com.jobconnect.jobs.dto;

import java.time.Instant;
import java.util.List;

public record JobResponse(Long id, String title, CompanySummary company, String location, String employmentType,
        Long salaryMin, Long salaryMax, int experienceYears, List<String> skills, Instant createdAt, Instant expiresAt, String category, String level, String workMode, boolean cvRequired) {
    public record CompanySummary(Long id, String name, String logoText) {}
    public record Detail(JobResponse job, String description, String requirements, String benefits, boolean published) {}
    public record Page(List<JobResponse> items, long totalElements, int totalPages, int page, int size) {}
}
