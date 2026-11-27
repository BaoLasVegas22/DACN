package com.jobconnect.auth.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

public record VerificationRequest(
        @NotBlank(message = "Thiếu mã xác thực email.")
        @Pattern(regexp = "[A-Za-z0-9_-]{43}", message = "Mã xác thực email không hợp lệ.") String token
) {
    @Override public String toString() { return "VerificationRequest[REDACTED]"; }
}
