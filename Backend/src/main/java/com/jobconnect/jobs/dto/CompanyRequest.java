package com.jobconnect.jobs.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CompanyRequest(
        @NotBlank @Size(max = 150) String name,
        @NotBlank @Size(max = 20) String logoText,
        @Size(max = 2000) String description,
        @Size(max = 150) String location,
        @Size(max = 255) String website,
        @Size(max = 80) String companySize) {}
