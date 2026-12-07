package com.jobconnect.admin.dto;
import java.time.Instant;
public record AdminSettingResponse(String key, String value, Instant updatedAt) {}
