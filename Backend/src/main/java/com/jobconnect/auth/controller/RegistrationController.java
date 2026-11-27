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

    public RegistrationController(RegistrationService registrationService) {
        this.registrationService = registrationService;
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
        return Map.of("message", "Email đã được xác thực. Bạn có thể đăng nhập sau khi chức năng đăng nhập được kết nối.");
    }
}
