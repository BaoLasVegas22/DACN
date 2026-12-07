package com.jobconnect.candidate.dto;

import java.time.Instant;

public record CandidateProfileResponse(String id, String fullName, String email, String desiredTitle,
        String phone, String location, String skills, String bio, Instant updatedAt) {}
