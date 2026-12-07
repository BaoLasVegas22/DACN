package com.jobconnect.auth.service;

import com.jobconnect.auth.dto.AuthenticatedUser;
import com.jobconnect.auth.dto.LoginRequest;
import com.jobconnect.auth.entity.AccountStatus;
import com.jobconnect.auth.repository.UserAccountRepository;
import com.jobconnect.common.ApiException;
import java.util.Locale;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.AuthenticationServiceException;
import org.springframework.security.authentication.DisabledException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.AuthenticationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class LoginService {
    private final AuthenticationManager authenticationManager;
    private final UserAccountRepository users;

    public LoginService(AuthenticationManager authenticationManager, UserAccountRepository users) {
        this.authenticationManager = authenticationManager;
        this.users = users;
    }

    public Authentication authenticate(LoginRequest request) {
        Authentication authentication;
        try {
            authentication = authenticationManager.authenticate(UsernamePasswordAuthenticationToken.unauthenticated(
                    request.email().toLowerCase(Locale.ROOT), request.password()));
        } catch (DisabledException error) {
            var state = users.findByEmail(request.email().trim().toLowerCase(Locale.ROOT)).map(u -> u.getStatus()).orElse(null);
            if (state == AccountStatus.PENDING_COMPANY_REVIEW) throw new ApiException(HttpStatus.FORBIDDEN, "COMPANY_REVIEW_PENDING", "Công ty đang chờ quản trị viên xác minh. Bạn sẽ nhận email kích hoạt sau khi được duyệt.");
            if (state == AccountStatus.COMPANY_REJECTED) throw new ApiException(HttpStatus.FORBIDDEN, "COMPANY_REJECTED", "Đăng ký công ty chưa được chấp thuận. Vui lòng liên hệ quản trị viên.");
            if (state == AccountStatus.SUSPENDED)throw new ApiException(HttpStatus.FORBIDDEN,"ACCOUNT_DISABLED","Tài khoản đã bị tạm khóa. Vui lòng liên hệ quản trị viên.");
            throw new ApiException(HttpStatus.FORBIDDEN, "EMAIL_NOT_VERIFIED",
                    "Vui lòng xác thực email trước khi đăng nhập. Hãy kiểm tra thư xác thực đã nhận.");
        } catch (AuthenticationServiceException error) {
            throw new ApiException(HttpStatus.SERVICE_UNAVAILABLE, "AUTHENTICATION_UNAVAILABLE",
                    "Chưa thể kiểm tra tài khoản. Vui lòng thử lại sau.");
        } catch (AuthenticationException error) {
            throw invalidCredentials();
        }
        String requiredRole = "ROLE_" + request.accountType().toUpperCase(Locale.ROOT);
        if (authentication.getAuthorities().stream().noneMatch(authority -> authority.getAuthority().equals(requiredRole))) {
            throw invalidCredentials();
        }
        return authentication;
    }

    @Transactional(readOnly = true)
    public AuthenticatedUser currentUser(String email) {
        var user = users.findByEmail(email).filter(account -> account.getStatus() == AccountStatus.ACTIVE)
                .orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "AUTHENTICATION_REQUIRED", "Vui lòng đăng nhập."));
        return new AuthenticatedUser(user.getId(), user.getFullName(), user.getEmail(),
                user.getAccountType().name().toLowerCase(Locale.ROOT));
    }

    public int credentialVersion(String email) { return users.findByEmail(email.trim().toLowerCase(Locale.ROOT)).orElseThrow(this::invalidCredentials).getCredentialVersion(); }

    private ApiException invalidCredentials() {
        return new ApiException(HttpStatus.UNAUTHORIZED, "INVALID_CREDENTIALS", "Email, mật khẩu hoặc vai trò không đúng.");
    }
}
