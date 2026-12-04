package com.jobconnect.candidate.dto;

import java.time.Instant;

public record CandidateCvResponse(Long id, String fileName, String fileUrl, boolean defaultCv, Instant createdAt) {}
