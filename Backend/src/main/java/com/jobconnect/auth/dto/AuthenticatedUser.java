package com.jobconnect.auth.dto;

public record AuthenticatedUser(String id, String fullName, String email, String accountType) {}
