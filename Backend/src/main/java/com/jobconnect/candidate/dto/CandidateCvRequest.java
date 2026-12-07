package com.jobconnect.candidate.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CandidateCvRequest(@NotBlank @Size(max = 255) String fileName, @Size(max = 500) String fileUrl) {}
