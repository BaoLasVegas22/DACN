package com.jobconnect.recruitment.controller;

import com.jobconnect.recruitment.dto.AiRequests.*;
import com.jobconnect.recruitment.service.AiService;
import jakarta.validation.Valid;
import java.security.Principal;
import org.springframework.web.bind.annotation.*;

@RestController @RequestMapping("/api/recruitment")
public class AiController {
 private final AiService service;
 public AiController(AiService service){this.service=service;}
 @GetMapping("/ai/status") public Object status(Principal p){return service.status(p.getName());}
 @GetMapping("/ai/candidates") public Object candidates(Principal p,@RequestParam long jobId,@RequestParam(defaultValue="0") int page){return service.screeningCandidates(p.getName(),jobId,page);}
 @PostMapping("/ai/recommendations") public Object recommendations(Principal p,@Valid @RequestBody Recommendations request){return service.recommendations(p.getName(),request);}
 @PostMapping("/ai/screening") public Object screening(Principal p,@Valid @RequestBody Screening request){return service.screening(p.getName(),request);}
 @PostMapping("/ai/chat") public Object chat(Principal p,@Valid @RequestBody Chat request){return service.chat(p.getName(),request);}
 @GetMapping("/admin/ai") public Object admin(Principal p){return service.adminStatus(p.getName());}
 @PutMapping("/admin/ai") public Object settings(Principal p,@Valid @RequestBody Settings request){return service.settings(p.getName(),request);}
}
