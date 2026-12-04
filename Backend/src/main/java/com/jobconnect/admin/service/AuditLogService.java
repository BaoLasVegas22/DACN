package com.jobconnect.admin.service;
import com.jobconnect.admin.dto.AuditLogResponse;
import com.jobconnect.admin.entity.AuditLog;
import com.jobconnect.admin.repository.AuditLogRepository;
import java.time.Clock;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
@Service
public class AuditLogService {
    private final AuditLogRepository logs; private final Clock clock;
    public AuditLogService(AuditLogRepository logs, Clock clock) { this.logs = logs; this.clock = clock; }
    @Transactional public void record(String actor, String action, String type, String id, String details) { logs.save(new AuditLog(actor, action, type, id, details, clock.instant())); }
    @Transactional(readOnly = true) public List<AuditLogResponse> list() { return logs.findTop100ByOrderByCreatedAtDesc().stream().map(v -> new AuditLogResponse(v.getId(), v.getActorEmail(), v.getAction(), v.getTargetType(), v.getTargetId(), v.getDetails(), v.getCreatedAt())).toList(); }
}
