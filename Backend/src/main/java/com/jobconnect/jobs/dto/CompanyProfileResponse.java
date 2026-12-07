package com.jobconnect.jobs.dto;

public record CompanyProfileResponse(Long id, String name, String logoText, String description,
        String location, String website, String companySize) {}
