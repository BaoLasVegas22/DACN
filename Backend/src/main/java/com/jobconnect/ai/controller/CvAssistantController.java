package com.jobconnect.ai.controller;

import com.jobconnect.ai.dto.CvAssistantRequest;
import com.jobconnect.ai.dto.CvAssistantResponse;
import com.jobconnect.ai.service.CvAssistantService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/ai")
public class CvAssistantController {
    private final CvAssistantService service;

    public CvAssistantController(CvAssistantService service) {
        this.service = service;
    }

    @PostMapping("/cv-assistant")
    public CvAssistantResponse rewrite(@Valid @RequestBody CvAssistantRequest request) {
        return service.rewrite(request);
    }
}
