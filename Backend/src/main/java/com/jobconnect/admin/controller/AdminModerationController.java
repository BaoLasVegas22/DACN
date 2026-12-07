package com.jobconnect.admin.controller;
import com.jobconnect.admin.dto.AdminJobResponse;
import com.jobconnect.admin.service.AdminModerationService;
import java.util.List;
import org.springframework.web.bind.annotation.*;
import java.security.Principal;
@RestController @RequestMapping("/api/admin/moderation")
public class AdminModerationController {
    private final AdminModerationService service;
    public AdminModerationController(AdminModerationService service) { this.service = service; }
    @GetMapping("/jobs") public List<AdminJobResponse> jobs() { return service.jobs(); }
    @PatchMapping("/jobs/{id}") public AdminJobResponse publish(@PathVariable Long id, @RequestParam boolean published, Principal principal) { return service.publish(principal.getName(), id, published); }
}
