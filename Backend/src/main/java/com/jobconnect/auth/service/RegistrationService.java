package com.jobconnect.auth.service;

import com.jobconnect.auth.config.AuthProperties;
import com.jobconnect.auth.dto.RegistrationRequest;
import com.jobconnect.auth.entity.*;
import com.jobconnect.auth.repository.*;
import com.jobconnect.common.ApiException;
import java.time.Clock;
import java.util.Locale;
import java.util.Map;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class RegistrationService {
    private final UserAccountRepository users;
    private final EmailVerificationTokenRepository tokens;
    private final PasswordEncoder passwordEncoder;
    private final VerificationTokenService tokenService;
    private final VerificationMailService mailService;
    private final AuthProperties properties;
    private final Clock clock;

    public RegistrationService(UserAccountRepository users, EmailVerificationTokenRepository tokens,
            PasswordEncoder passwordEncoder, VerificationTokenService tokenService,
            VerificationMailService mailService, AuthProperties properties, Clock clock) {
        this.users = users;
        this.tokens = tokens;
        this.passwordEncoder = passwordEncoder;
        this.tokenService = tokenService;
        this.mailService = mailService;
        this.properties = properties;
        this.clock = clock;
    }

    @Transactional
    public void register(RegistrationRequest request) {
        String email = request.email().trim().toLowerCase(Locale.ROOT);
        if (users.existsByEmail(email)) throw duplicateEmail();
        var now = clock.instant();
        var user = new UserAccount(request.fullName().trim(), email, passwordEncoder.encode(request.password()),
                AccountType.valueOf(request.accountType().toUpperCase(Locale.ROOT)), now);
        try {
            // The unique constraint remains authoritative under concurrent requests.
            users.saveAndFlush(user);
        } catch (DataIntegrityViolationException exception) {
            throw duplicateEmail();
        }
        String rawToken = tokenService.generate();
        tokens.saveAndFlush(new EmailVerificationToken(user, tokenService.hash(rawToken), now.plus(properties.verificationTtl())));
        // SMTP failure rolls back both the account and its token.
        mailService.send(user, rawToken);
    }

    @Transactional
    public void verifyEmail(String rawToken) {
        var token = tokens.findByTokenHash(tokenService.hash(rawToken)).orElseThrow(this::invalidToken);
        var now = clock.instant();
        if (token.getUsedAt() != null) throw invalidToken();
        if (!token.getExpiresAt().isAfter(now)) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "VERIFICATION_TOKEN_EXPIRED", "Liên kết xác thực đã hết hạn.");
        }
        token.getUser().verifyEmail(now);
        token.consume(now);
    }

    @Transactional
    public void resendVerification(String rawEmail) {
        String email = rawEmail.trim().toLowerCase(Locale.ROOT);
        var user = users.findByEmail(email).orElse(null);
        if (user == null || user.getStatus() != AccountStatus.PENDING_VERIFICATION) return;

        var now = clock.instant();
        String rawToken = tokenService.generate();
        tokens.saveAndFlush(new EmailVerificationToken(user, tokenService.hash(rawToken),
                now.plus(properties.verificationTtl())));
        mailService.send(user, rawToken);
    }

    private ApiException duplicateEmail() {
        return new ApiException(HttpStatus.CONFLICT, "EMAIL_ALREADY_REGISTERED", "Email này đã được đăng ký.",
                Map.of("email", "Email này đã được đăng ký. Vui lòng dùng email khác."));
    }

    private ApiException invalidToken() {
        return new ApiException(HttpStatus.BAD_REQUEST, "INVALID_VERIFICATION_TOKEN", "Liên kết xác thực không hợp lệ hoặc đã được sử dụng.");
    }
}
