package com.jobconnect.recruitment.controller;

import com.jobconnect.recruitment.service.WorkspaceService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.security.Principal;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController @RequestMapping("/api/recruitment")
public class WorkspaceController {
 private final WorkspaceService service;
 public WorkspaceController(WorkspaceService service){this.service=service;}
 public record Catalog(@Pattern(regexp="category|skill") @NotNull String type,@NotBlank @Size(max=100) String name){}
 public record Enabled(boolean enabled){}
 public record Role(@Pattern(regexp="candidate|employer") @NotNull String accountType){}
 private Map<String,String> ok(){return Map.of("message","Đã cập nhật thành công.");}
 @GetMapping("/dashboard") public Object dashboard(Principal p){return service.dashboard(p.getName());}
 @GetMapping("/admin/statistics") public Object statistics(Principal p){return service.statistics(p.getName());}
 @GetMapping("/admin/users") public Object users(Principal p,@RequestParam(defaultValue="") String q,@RequestParam(defaultValue="") String status,@RequestParam(defaultValue="") String accountType,@RequestParam(defaultValue="0") int page){return service.users(p.getName(),q,status,accountType,page);}
 @GetMapping("/admin/activity") public Object activity(Principal p,@RequestParam(defaultValue="") String q,@RequestParam(defaultValue="0") int page){return service.activity(p.getName(),q,page);}
 @GetMapping("/admin/catalog") public Object catalog(Principal p){return service.catalog(p.getName());}
 @PostMapping("/admin/catalog") @ResponseStatus(HttpStatus.CREATED) public Object addCatalog(Principal p,@Valid @RequestBody Catalog body){return service.addCatalog(p.getName(),body.type(),body.name());}
 @PatchMapping("/admin/catalog/{type}/{code}") public Object catalogState(Principal p,@PathVariable String type,@PathVariable String code,@Valid @RequestBody Enabled body){service.catalogState(p.getName(),type,code,body.enabled());return ok();}
 @PatchMapping("/admin/users/{id}/role") public Object role(Principal p,@PathVariable String id,@Valid @RequestBody Role body){service.changeRole(p.getName(),id,body.accountType());return ok();}
}
