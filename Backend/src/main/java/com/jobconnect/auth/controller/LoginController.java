package com.jobconnect.auth.controller;

import com.jobconnect.auth.dto.AuthenticatedUser;
import com.jobconnect.auth.dto.LoginRequest;
import com.jobconnect.auth.dto.LoginResponse;
import com.jobconnect.auth.service.LoginService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.authentication.session.SessionAuthenticationStrategy;
import org.springframework.security.web.context.SecurityContextRepository;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/auth")
public class LoginController {
    private final LoginService loginService;
    private final SecurityContextRepository contexts;
    private final SessionAuthenticationStrategy sessions;

    public LoginController(LoginService loginService, SecurityContextRepository contexts, SessionAuthenticationStrategy sessions) {
        this.loginService = loginService;
        this.contexts = contexts;
        this.sessions = sessions;
    }

    @PostMapping("/login")
    public LoginResponse login(@Valid @RequestBody LoginRequest credentials,
            HttpServletRequest request, HttpServletResponse response) {
        var authentication = loginService.authenticate(credentials);
        var user = loginService.currentUser(authentication.getName());
        // Rotate the anonymous session ID and clear its CSRF token before persisting authentication in Redis.
        sessions.onAuthentication(authentication, request, response);
        var context = SecurityContextHolder.createEmptyContext();
        context.setAuthentication(authentication);
        SecurityContextHolder.setContext(context);
        contexts.saveContext(context, request, response);
        return new LoginResponse("Đăng nhập thành công.", user);
    }

    @GetMapping("/me")
    public AuthenticatedUser me(Authentication authentication) {
        return loginService.currentUser(authentication.getName());
    }
}
