package com.jobconnect.jobs.controller;

import com.jobconnect.jobs.dto.*;
import com.jobconnect.jobs.service.EmployerJobService;
import jakarta.validation.Valid;
import java.security.Principal;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/employer")
public class EmployerJobController {
    private final EmployerJobService service;
    public EmployerJobController(EmployerJobService service) { this.service = service; }
    @GetMapping("/company") public CompanyProfileResponse company(Principal principal) { return service.company(principal.getName()); }
    @PutMapping("/company") public CompanyProfileResponse saveCompany(@Valid @RequestBody CompanyRequest request, Principal principal) { return service.saveCompany(principal.getName(), request); }
    @GetMapping("/jobs") public List<JobResponse.Detail> jobs(Principal principal) { return service.jobs(principal.getName()); }
    @PostMapping("/jobs") @ResponseStatus(HttpStatus.CREATED) public JobResponse.Detail create(@Valid @RequestBody JobPostingRequest request, Principal principal) { return service.createJob(principal.getName(), request); }
    @PutMapping("/jobs/{id}") public JobResponse.Detail update(@PathVariable Long id, @Valid @RequestBody JobPostingRequest request, Principal principal) { return service.updateJob(principal.getName(), id, request); }
    @DeleteMapping("/jobs/{id}") @ResponseStatus(HttpStatus.NO_CONTENT) public void delete(@PathVariable Long id, Principal principal) { service.deleteJob(principal.getName(), id); }
}
