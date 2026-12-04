package com.jobconnect.admin.dto;
import com.jobconnect.auth.entity.*;
import java.time.Instant;
public record AdminUserResponse(String id, String fullName, String email, AccountType accountType, AccountStatus status, Instant createdAt) {}
