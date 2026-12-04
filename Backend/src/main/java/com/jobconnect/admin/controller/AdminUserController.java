package com.jobconnect.admin.controller;
import com.jobconnect.admin.dto.AdminUserResponse;
import com.jobconnect.admin.service.AdminUserService;
import java.util.List;
import org.springframework.web.bind.annotation.*;
import java.security.Principal;
@RestController @RequestMapping("/api/admin/users")
public class AdminUserController {
    private final AdminUserService service;
    public AdminUserController(AdminUserService service) { this.service = service; }
    @GetMapping public List<AdminUserResponse> list() { return service.list(); }
    @PatchMapping("/{id}/activate") public AdminUserResponse activate(@PathVariable String id, Principal principal) { return service.activate(principal.getName(), id); }
}
