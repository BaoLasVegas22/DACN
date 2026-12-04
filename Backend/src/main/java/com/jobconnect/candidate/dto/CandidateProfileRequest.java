package com.jobconnect.candidate.dto;

import jakarta.validation.constraints.Size;

public record CandidateProfileRequest(
        @Size(max = 150) String desiredTitle,
        @Size(max = 30) String phone,
        @Size(max = 150) String location,
        @Size(max = 2000) String skills,
        @Size(max = 3000) String bio) {}
