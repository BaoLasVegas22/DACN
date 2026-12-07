package com.jobconnect.auth.dto;
import jakarta.validation.constraints.*;
public record ResetPasswordRequest(@NotBlank @Pattern(regexp = "[A-Za-z0-9_-]{43}") String token, @NotBlank @Size(min = 6, max = 1024) String password) {}
