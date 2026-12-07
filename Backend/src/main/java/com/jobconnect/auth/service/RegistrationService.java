package com.jobconnect.auth.service;

import com.jobconnect.auth.config.AuthProperties;
import com.jobconnect.auth.dto.RegistrationRequest;
import com.jobconnect.auth.entity.*;
import com.jobconnect.auth.repository.*;
import com.jobconnect.common.ApiException;
import com.jobconnect.recruitment.repository.RecruitmentRepository;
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
    private final RecruitmentRepository db;

    public RegistrationService(UserAccountRepository users, EmailVerificationTokenRepository tokens,
            PasswordEncoder passwordEncoder, VerificationTokenService tokenService,
            VerificationMailService mailService, AuthProperties properties, Clock clock, RecruitmentRepository db) {
        this.db = db;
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
        boolean employer = "employer".equals(request.accountType());
        if (employer) {
            requireCompanyField(request.companyName(), "companyName", "Vui lòng nhập tên pháp lý của công ty.");
            requireCompanyField(request.registrationNumber(), "registrationNumber", "Vui lòng nhập mã số doanh nghiệp hoặc mã số thuế.");
            requireCompanyField(request.companyAddress(), "companyAddress", "Vui lòng nhập địa chỉ đăng ký của công ty.");
        }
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
        if (employer) {
            String name = request.companyName().strip();
            db.update("INSERT INTO companies(owner_id,name,logo_text,registration_number,address) VALUES(?,?,?,?,?)",
                    user.getId(), name, name.substring(0, name.offsetByCodePoints(0, 1)), request.registrationNumber().strip(), request.companyAddress().strip());
        } else {
            sendActivation(user);
        }
    }

    private void requireCompanyField(String value, String field, String message) {
        if (value == null || value.isBlank())
            throw new ApiException(HttpStatus.BAD_REQUEST, "INVALID_PARAMETERS", message, Map.of(field, message));
    }

    public void sendActivation(UserAccount user) {
        var now = clock.instant();
        String rawToken = tokenService.generate();
        tokens.saveAndFlush(new EmailVerificationToken(user, tokenService.hash(rawToken), now.plus(properties.verificationTtl())));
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
        var user = users.lockById(token.getUser().getId()).orElseThrow(this::invalidToken);
        if (user.getStatus() != AccountStatus.PENDING_VERIFICATION) throw invalidToken();
        user.verifyEmail(now);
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
