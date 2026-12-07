package com.jobconnect.applications.dto;

import com.jobconnect.applications.entity.ApplicationStatus;
import java.time.Instant;

public record ApplicationResponse(Long id, Long jobId, String jobTitle, String companyName,
        String candidateName, String candidateEmail, ApplicationStatus status, String coverLetter,
        String resumeUrl, Instant createdAt, Instant updatedAt) {}
