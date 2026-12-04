package com.jobconnect.ai.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CvAssistantRequest(
        @NotBlank @Size(max = 12000) String cvText,
        @NotBlank @Size(max = 12000) String jobDescription) {}
