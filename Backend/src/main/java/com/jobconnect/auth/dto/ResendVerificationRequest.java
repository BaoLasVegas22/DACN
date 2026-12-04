package com.jobconnect.auth.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record ResendVerificationRequest(
        @NotBlank(message = "Vui lòng nhập địa chỉ email.")
        @Email(message = "Địa chỉ email không đúng định dạng.")
        @Size(max = 254, message = "Email không được vượt quá 254 ký tự.") String email) {
}
