package com.jobconnect.admin.service;
import com.jobconnect.admin.dto.*;
import com.jobconnect.admin.entity.AdminSetting;
import com.jobconnect.admin.repository.AdminSettingRepository;
import java.time.Clock;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
@Service
public class AdminConfigurationService {
    private final AdminSettingRepository settings; private final Clock clock; private final AuditLogService audit;
    public AdminConfigurationService(AdminSettingRepository settings, Clock clock, AuditLogService audit) { this.settings = settings; this.clock = clock; this.audit = audit; }
    @Transactional(readOnly = true) public List<AdminSettingResponse> list() { return settings.findAll().stream().map(this::response).toList(); }
    @Transactional public AdminSettingResponse save(String actor, String key, AdminSettingRequest request) { var setting = settings.findById(key).orElseGet(() -> new AdminSetting(key, request.value().trim(), clock.instant())); setting.update(request.value().trim(), clock.instant()); audit.record(actor, "UPDATE_SETTING", "SETTING", key, request.value().trim()); return response(settings.save(setting)); }
    private AdminSettingResponse response(AdminSetting value) { return new AdminSettingResponse(value.getKey(), value.getValue(), value.getUpdatedAt()); }
}
