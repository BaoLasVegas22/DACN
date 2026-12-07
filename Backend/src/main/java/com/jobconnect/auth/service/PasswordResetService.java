package com.jobconnect.auth.service;
import com.jobconnect.auth.dto.ResetPasswordRequest;
import com.jobconnect.auth.entity.*;
import com.jobconnect.auth.repository.*;
import com.jobconnect.common.ApiException;
import java.time.*;
import java.util.Locale;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
@Service
public class PasswordResetService {
    private final UserAccountRepository users; private final PasswordResetTokenRepository tokens; private final VerificationTokenService tokenService; private final PasswordResetMailService mail; private final PasswordEncoder encoder; private final Clock clock;
    public PasswordResetService(UserAccountRepository users, PasswordResetTokenRepository tokens, VerificationTokenService tokenService, PasswordResetMailService mail, PasswordEncoder encoder, Clock clock) { this.users = users; this.tokens = tokens; this.tokenService = tokenService; this.mail = mail; this.encoder = encoder; this.clock = clock; }
    @Transactional public void request(String rawEmail) { var user = users.findByEmail(rawEmail.trim().toLowerCase(Locale.ROOT)).filter(u -> u.getStatus() == AccountStatus.ACTIVE).orElse(null); if (user == null) return; var raw = tokenService.generate(); tokens.save(new PasswordResetToken(tokenService.hash(raw), user, Instant.now(clock).plus(Duration.ofMinutes(30)))); mail.send(user, raw); }
    @Transactional public void reset(ResetPasswordRequest request) { var token = tokens.findByTokenHash(tokenService.hash(request.token())).filter(t -> !t.isUsed() && t.getExpiresAt().isAfter(Instant.now(clock))).orElseThrow(() -> new ApiException(HttpStatus.BAD_REQUEST, "RESET_TOKEN_INVALID", "Liên kết đặt lại mật khẩu không hợp lệ hoặc đã hết hạn.")); token.getUser().changePassword(encoder.encode(request.password())); token.use(Instant.now(clock)); tokens.save(token); }
}
