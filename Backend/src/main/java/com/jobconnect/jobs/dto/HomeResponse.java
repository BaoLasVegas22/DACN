package com.jobconnect.jobs.dto;

import java.util.List;

public record HomeResponse(Stats stats, List<JobResponse.CompanySummary> companies, List<JobResponse> featuredJobs,
        List<Category> categories, List<String> locations) {
    public record Stats(long jobCount, long companyCount) {}
    public record Category(String name, String keyword, String icon, long jobCount, String code) {}
}
