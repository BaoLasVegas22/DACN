package com.jobconnect.applications.controller;

import com.jobconnect.applications.dto.*;
import com.jobconnect.applications.service.ApplicationService;
import jakarta.validation.Valid;
import java.security.Principal;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/applications")
public class ApplicationController {
    private final ApplicationService service;

    public ApplicationController(ApplicationService service) { this.service = service; }

    @GetMapping
    public List<ApplicationResponse> mine(Principal principal) { return service.mine(principal.getName()); }

    @PostMapping("/jobs/{jobId}")
    @ResponseStatus(HttpStatus.CREATED)
    public ApplicationResponse apply(@PathVariable Long jobId, @Valid @RequestBody ApplicationRequest request, Principal principal) {
        return service.apply(principal.getName(), jobId, request);
    }

    @DeleteMapping("/{id}")
    public void withdraw(@PathVariable Long id, Principal principal) { service.withdraw(principal.getName(), id); }

    @GetMapping("/employer")
    public List<ApplicationResponse> employerApplications(Principal principal) { return service.employerApplications(principal.getName()); }

    @PatchMapping("/{id}/status")
    public ApplicationResponse updateStatus(@PathVariable Long id, @Valid @RequestBody ApplicationStatusRequest request, Principal principal) {
        return service.updateStatus(principal.getName(), id, request.status());
    }
}
