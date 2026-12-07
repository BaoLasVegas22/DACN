package com.jobconnect.interviews.dto;

import com.jobconnect.interviews.entity.InterviewStatus;
import java.time.Instant;

public record InterviewResponse(Long id, Long applicationId, Long jobId, String jobTitle, String companyName,
        String candidateName, String candidateEmail, Instant scheduledAt, String mode, String location,
        String note, InterviewStatus status) {}
