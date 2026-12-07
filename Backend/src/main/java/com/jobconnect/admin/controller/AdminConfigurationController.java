package com.jobconnect.admin.controller;
import com.jobconnect.admin.dto.*;
import com.jobconnect.admin.service.AdminConfigurationService;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.web.bind.annotation.*;
import java.security.Principal;
@RestController @RequestMapping("/api/admin/config")
public class AdminConfigurationController {
    private final AdminConfigurationService service;
    public AdminConfigurationController(AdminConfigurationService service) { this.service = service; }
    @GetMapping public List<AdminSettingResponse> list() { return service.list(); }
    @PutMapping("/{key}") public AdminSettingResponse save(@PathVariable String key, @Valid @RequestBody AdminSettingRequest request, Principal principal) { return service.save(principal.getName(), key, request); }
}
