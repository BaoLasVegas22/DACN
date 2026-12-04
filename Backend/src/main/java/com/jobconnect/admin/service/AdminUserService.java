package com.jobconnect.admin.service;
import com.jobconnect.admin.dto.AdminUserResponse;
import com.jobconnect.auth.entity.UserAccount;
import com.jobconnect.auth.repository.UserAccountRepository;
import com.jobconnect.common.ApiException;
import java.time.Clock;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
@Service
public class AdminUserService {
    private final UserAccountRepository users; private final Clock clock; private final AuditLogService audit;
    public AdminUserService(UserAccountRepository users, Clock clock, AuditLogService audit) { this.users = users; this.clock = clock; this.audit = audit; }
    @Transactional(readOnly = true) public List<AdminUserResponse> list() { return users.findAll().stream().map(this::response).toList(); }
    @Transactional public AdminUserResponse activate(String actor, String id) { var user = users.findById(id).orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "USER_NOT_FOUND", "Không tìm thấy tài khoản.")); user.activate(clock.instant()); audit.record(actor, "ACTIVATE_USER", "USER", id, user.getEmail()); return response(user); }
    private AdminUserResponse response(UserAccount u) { return new AdminUserResponse(u.getId(), u.getFullName(), u.getEmail(), u.getAccountType(), u.getStatus(), u.getCreatedAt()); }
}
