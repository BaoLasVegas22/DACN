package com.jobconnect.auth.controller;

import com.jobconnect.auth.dto.*;
import com.jobconnect.auth.service.RegistrationService;
import jakarta.validation.Valid;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/auth")
public class RegistrationController {
    private final RegistrationService registrationService;
    private final com.jobconnect.auth.service.AuthRateLimiter limiter;

    public RegistrationController(RegistrationService registrationService, com.jobconnect.auth.service.AuthRateLimiter limiter) {
        this.registrationService = registrationService;this.limiter=limiter;
    }

    @GetMapping("/csrf")
    public Map<String, String> csrf(CsrfToken token) {
        return Map.of("token", token.getToken(), "headerName", token.getHeaderName());
    }

    @PostMapping("/register")
    @ResponseStatus(HttpStatus.CREATED)
    public RegistrationResponse register(@Valid @RequestBody RegistrationRequest request,jakarta.servlet.http.HttpServletRequest servlet) {
        limiter.limit("register:"+servlet.getRemoteAddr(),30,java.time.Duration.ofMinutes(10));
        registrationService.register(request);
        if ("employer".equals(request.accountType()))
            return new RegistrationResponse("Đã gửi hồ sơ công ty. Bạn sẽ nhận email kích hoạt khi quản trị viên duyệt đăng ký.", true);
        return new RegistrationResponse("Đăng ký thành công. Vui lòng kiểm tra email để kích hoạt tài khoản.", true);
    }

    @PostMapping("/verify-email")
    public Map<String, String> verifyEmail(@Valid @RequestBody VerificationRequest request) {
        registrationService.verifyEmail(request.token());
        return Map.of("message", "Email đã được xác thực. Bạn có thể đăng nhập ngay.");
    }
}
