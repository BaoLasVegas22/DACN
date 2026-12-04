package com.jobconnect.auth.controller;

import com.jobconnect.auth.dto.*;
import com.jobconnect.auth.service.RegistrationService;
import com.jobconnect.auth.service.PasswordResetService;
import jakarta.validation.Valid;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/auth")
public class RegistrationController {
    private final RegistrationService registrationService;
    private final PasswordResetService passwordResetService;

    public RegistrationController(RegistrationService registrationService, PasswordResetService passwordResetService) {
        this.registrationService = registrationService; this.passwordResetService = passwordResetService;
    }

    @GetMapping("/csrf")
    public Map<String, String> csrf(CsrfToken token) {
        return Map.of("token", token.getToken(), "headerName", token.getHeaderName());
    }

    @PostMapping("/register")
    @ResponseStatus(HttpStatus.CREATED)
    public RegistrationResponse register(@Valid @RequestBody RegistrationRequest request) {
        registrationService.register(request);
        return new RegistrationResponse("Đăng ký thành công. Vui lòng kiểm tra email để kích hoạt tài khoản.", true);
    }

    @PostMapping("/verify-email")
    public Map<String, String> verifyEmail(@Valid @RequestBody VerificationRequest request) {
        registrationService.verifyEmail(request.token());
        return Map.of("message", "Email đã được xác thực. Bạn có thể đăng nhập ngay.");
    }

    @PostMapping("/resend-verification")
    public Map<String, String> resendVerification(@Valid @RequestBody ResendVerificationRequest request) {
        registrationService.resendVerification(request.email());
        return Map.of("message", "Nếu email chưa được xác thực, liên kết mới đã được gửi.");
    }
    @PostMapping("/forgot-password") public Map<String, String> forgotPassword(@Valid @RequestBody ForgotPasswordRequest request) { passwordResetService.request(request.email()); return Map.of("message", "Nếu email tồn tại, liên kết đặt lại mật khẩu đã được gửi."); }
    @PostMapping("/reset-password") public Map<String, String> resetPassword(@Valid @RequestBody ResetPasswordRequest request) { passwordResetService.reset(request); return Map.of("message", "Mật khẩu đã được cập nhật. Bạn có thể đăng nhập."); }
}
