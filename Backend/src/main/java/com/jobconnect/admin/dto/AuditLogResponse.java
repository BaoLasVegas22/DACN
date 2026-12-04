package com.jobconnect.admin.dto;
import java.time.Instant;
public record AuditLogResponse(Long id, String actorEmail, String action, String targetType, String targetId, String details, Instant createdAt) {}
