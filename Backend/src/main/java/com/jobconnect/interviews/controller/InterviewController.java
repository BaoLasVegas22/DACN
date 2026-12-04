package com.jobconnect.interviews.controller;

import com.jobconnect.interviews.dto.*;
import com.jobconnect.interviews.service.InterviewService;
import jakarta.validation.Valid;
import java.security.Principal;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/interviews")
public class InterviewController {
    private final InterviewService service;
    public InterviewController(InterviewService service) { this.service = service; }
    @GetMapping public List<InterviewResponse> mine(Principal p) { return service.mine(p.getName()); }
    @GetMapping("/employer") public List<InterviewResponse> employer(Principal p) { return service.employer(p.getName()); }
    @PostMapping("/applications/{applicationId}") @ResponseStatus(HttpStatus.CREATED) public InterviewResponse create(@PathVariable Long applicationId, @Valid @RequestBody InterviewRequest request, Principal p) { return service.create(p.getName(), applicationId, request); }
    @PatchMapping("/{id}/status") public InterviewResponse status(@PathVariable Long id, @Valid @RequestBody InterviewStatusRequest request, Principal p) { return service.updateStatus(p.getName(), id, request.status()); }
    @DeleteMapping("/{id}") @ResponseStatus(HttpStatus.NO_CONTENT) public void cancel(@PathVariable Long id, Principal p) { service.cancel(p.getName(), id); }
}
