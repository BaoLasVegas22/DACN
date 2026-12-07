package com.jobconnect.admin.controller;
import com.jobconnect.admin.dto.AuditLogResponse;
import com.jobconnect.admin.service.AuditLogService;
import java.util.List;
import org.springframework.web.bind.annotation.*;
@RestController @RequestMapping("/api/admin/logs")
public class AuditLogController {
    private final AuditLogService service;
    public AuditLogController(AuditLogService service) { this.service = service; }
    @GetMapping public List<AuditLogResponse> list() { return service.list(); }
}
