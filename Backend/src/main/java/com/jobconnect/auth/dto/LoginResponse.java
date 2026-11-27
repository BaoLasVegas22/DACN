package com.jobconnect.auth.dto;

public record LoginResponse(String message, AuthenticatedUser user) {}
