package com.jobconnect.auth.dto;

import jakarta.validation.constraints.*;

public record RegistrationRequest(
        @NotBlank(message = "Vui lòng nhập họ và tên.")
        @Size(max = 150, message = "Họ và tên không được vượt quá 150 ký tự.") String fullName,
        @NotBlank(message = "Vui lòng nhập địa chỉ email.")
        @Email(message = "Địa chỉ email không đúng định dạng.")
        @Pattern(regexp = "^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$", message = "Địa chỉ email không đúng định dạng.")
        @Size(max = 254, message = "Email không được vượt quá 254 ký tự.") String email,
        @NotBlank(message = "Vui lòng nhập mật khẩu.")
        @Size(min = 6, max = 1024, message = "Mật khẩu cần có từ 6 đến 1024 ký tự.") String password,
        @NotBlank(message = "Vui lòng chọn vai trò.")
        @Pattern(regexp = "candidate|employer", message = "Chỉ được đăng ký vai trò ứng viên hoặc nhà tuyển dụng.") String accountType,
        @Size(max = 150) String companyName,
        @Size(max = 40) String registrationNumber,
        @Size(max = 300) String companyAddress
) {
    public RegistrationRequest {
        fullName = fullName == null ? null : fullName.trim();
        email = email == null ? null : email.trim();
    }
    @Override public String toString() { return "RegistrationRequest[REDACTED]"; }
}
