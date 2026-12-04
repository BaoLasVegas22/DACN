package com.jobconnect.admin.controller;
import com.jobconnect.admin.dto.AdminReportResponse;
import com.jobconnect.admin.service.AdminReportService;
import org.springframework.web.bind.annotation.*;
@RestController @RequestMapping("/api/admin/reports")
public class AdminReportController {
    private final AdminReportService service;
    public AdminReportController(AdminReportService service) { this.service = service; }
    @GetMapping public AdminReportResponse report() { return service.report(); }
}
