package com.jobconnect.admin.dto;
import java.time.Instant;
public record AdminJobResponse(Long id, String title, String companyName, String location, boolean published, Instant createdAt) {}
