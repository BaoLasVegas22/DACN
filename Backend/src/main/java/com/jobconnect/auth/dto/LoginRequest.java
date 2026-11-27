package com.jobconnect.auth.dto;

import jakarta.validation.constraints.*;

public record LoginRequest(
        @NotBlank(message = "Vui lòng nhập địa chỉ email.")
        @Email(message = "Địa chỉ email không đúng định dạng.")
        @Pattern(regexp = "^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$", message = "Địa chỉ email không đúng định dạng.")
        @Size(max = 254, message = "Email không được vượt quá 254 ký tự.") String email,
        @NotBlank(message = "Vui lòng nhập mật khẩu.")
        @Size(min = 6, max = 1024, message = "Mật khẩu cần có từ 6 đến 1024 ký tự.") String password,
        @NotBlank(message = "Vui lòng chọn vai trò.")
        @Pattern(regexp = "candidate|employer|admin", message = "Vai trò đăng nhập không hợp lệ.") String accountType
) {
    public LoginRequest { email = email == null ? null : email.trim(); }
    @Override public String toString() { return "LoginRequest[REDACTED]"; }
}
