package com.jobconnect.ai.controller;
import com.jobconnect.ai.dto.JobRecommendationResponse;
import com.jobconnect.ai.service.RecommendationService;
import com.jobconnect.ai.dto.CvScreeningResponse;
import com.jobconnect.ai.service.CvScreeningService;
import java.security.Principal;
import java.util.List;
import org.springframework.web.bind.annotation.*;
@RestController @RequestMapping("/api/ai")
public class RecommendationController {
    private final RecommendationService service;
    private final CvScreeningService screening;
    public RecommendationController(RecommendationService service, CvScreeningService screening) { this.service = service; this.screening = screening; }
    @GetMapping("/recommendations") public List<JobRecommendationResponse> recommendations(Principal principal) { return service.recommend(principal.getName()); }
    @GetMapping("/applications/{applicationId}/screening") public CvScreeningResponse screening(@PathVariable Long applicationId, Principal principal) { return screening.screen(principal.getName(), applicationId); }
}
