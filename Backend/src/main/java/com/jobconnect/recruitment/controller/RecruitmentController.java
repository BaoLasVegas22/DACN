package com.jobconnect.recruitment.controller;

import com.jobconnect.recruitment.dto.RecruitmentRequests.*;
import com.jobconnect.recruitment.service.RecruitmentService;
import jakarta.validation.Valid;
import java.security.Principal;
import java.util.*;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

@RestController @RequestMapping("/api/recruitment")
public class RecruitmentController {
 private final RecruitmentService service;
 public RecruitmentController(RecruitmentService service){this.service=service;}
 private Map<String,String> ok(){return Map.of("message","Đã cập nhật thành công.");}
 @GetMapping("/me") public Object me(Principal p){return service.me(p.getName());}
 @PutMapping("/profile") public Object profile(Principal p,@Valid @RequestBody Profile r){return service.profile(p.getName(),r);}
 @PostMapping("/profile/avatar") public Object avatar(Principal p,@RequestParam MultipartFile file){return service.saveAvatar(p.getName(),file);}
 @DeleteMapping("/profile/avatar") public Object deleteAvatar(Principal p){return service.deleteAvatar(p.getName());}
 @GetMapping("/profile/avatar") public ResponseEntity<byte[]> avatar(Principal p){return ResponseEntity.ok().contentType(MediaType.IMAGE_JPEG).cacheControl(CacheControl.noStore().cachePrivate()).header("X-Content-Type-Options","nosniff").body(service.avatar(p.getName()));}
 @GetMapping("/resumes") public Object resumes(Principal p){return service.resumes(p.getName());}
 @PostMapping("/resumes") @ResponseStatus(HttpStatus.CREATED) public Object resume(Principal p,@Valid @RequestBody Resume r){return service.saveResume(p.getName(),null,r);}
 @GetMapping("/resumes/{id}") public Object resume(Principal p,@PathVariable long id){return service.resume(p.getName(),id);}
 @PutMapping("/resumes/{id}") public Object resume(Principal p,@PathVariable long id,@Valid @RequestBody Resume r){return service.saveResume(p.getName(),id,r);}
 @DeleteMapping("/resumes/{id}") public Object deleteResume(Principal p,@PathVariable long id){service.deleteResume(p.getName(),id);return ok();}
 @PostMapping("/resumes/upload") @ResponseStatus(HttpStatus.CREATED) public Object upload(Principal p,@RequestParam MultipartFile file){return service.upload(p.getName(),file);}
 @GetMapping("/resumes/{id}/file") public ResponseEntity<byte[]> file(Principal p,@PathVariable long id){return pdf(service.resumeFile(p.getName(),id),id);}
 @GetMapping("/company") public Object company(Principal p){return service.company(p.getName());}
 @PutMapping("/company") public Object company(Principal p,@Valid @RequestBody Company r){return service.saveCompany(p.getName(),r);}
 @GetMapping("/jobs") public Object jobs(Principal p,@RequestParam(defaultValue="0") int page){return service.jobs(p.getName(),page);}
 @PostMapping("/jobs") @ResponseStatus(HttpStatus.CREATED) public Object job(Principal p,@Valid @RequestBody Posting r){return service.saveJob(p.getName(),null,r);}
 @PutMapping("/jobs/{id}") public Object job(Principal p,@PathVariable long id,@Valid @RequestBody Posting r){return service.saveJob(p.getName(),id,r);}
 @PostMapping("/jobs/{id}/submit") public Object submit(Principal p,@PathVariable long id){service.jobAction(p.getName(),id,true);return ok();}
 @PostMapping("/jobs/{id}/close") public Object close(Principal p,@PathVariable long id){service.jobAction(p.getName(),id,false);return ok();}
 @PostMapping("/applications") @ResponseStatus(HttpStatus.CREATED) public Object apply(Principal p,@Valid @RequestBody Apply r){return service.apply(p.getName(),r);}
 @GetMapping("/applications") public Object applications(Principal p,@RequestParam(defaultValue="0") int page){return service.applications(p.getName(),page);}
 @PatchMapping("/applications/{id}") public Object status(Principal p,@PathVariable long id,@Valid @RequestBody Status r){service.applicationStatus(p.getName(),id,r.status());return ok();}
 @PatchMapping("/applications/{id}/ai-consent") public Object consent(Principal p,@PathVariable long id,@Valid @RequestBody Enabled r){service.applicationConsent(p.getName(),id,r.enabled());return ok();}
 @GetMapping("/applications/{id}/resume") public Object snapshot(Principal p,@PathVariable long id){return service.applicationResume(p.getName(),id);}
 @GetMapping("/applications/{id}/file") public ResponseEntity<byte[]> snapshotFile(Principal p,@PathVariable long id){return pdf(service.applicationFile(p.getName(),id),id);}
 @PostMapping("/applications/{id}/interviews") public Object interview(Principal p,@PathVariable long id,@Valid @RequestBody Interview r){return service.interview(p.getName(),id,r);}
 @GetMapping("/interviews") public Object interviews(Principal p,@RequestParam(defaultValue="0") int page){return service.interviews(p.getName(),page);}
 @PatchMapping("/interviews/{id}") public Object interviewStatus(Principal p,@PathVariable long id,@Valid @RequestBody Status r){service.interviewStatus(p.getName(),id,r.status());return ok();}
 @GetMapping("/notifications/unread-count") public Object unreadNotifications(Principal p){return Map.of("count",service.unreadNotifications(p.getName()));}
 @GetMapping("/notifications") public Object notifications(Principal p,@RequestParam(defaultValue="0") int page,@RequestParam(required=false) Boolean read){return service.notifications(p.getName(),page,read);}
 @PatchMapping("/notifications/{id}") public Object read(Principal p,@PathVariable long id){service.readNotification(p.getName(),id);return ok();}
 @PostMapping("/reports") public Object report(Principal p,@Valid @RequestBody Report r){service.report(p.getName(),r);return ok();}
 @GetMapping("/candidates") public Object candidates(Principal p,@RequestParam(defaultValue="") String q,@RequestParam(defaultValue="0") int page){return service.candidates(p.getName(),q,page);}
 @GetMapping("/admin") public Object admin(Principal p,@RequestParam(defaultValue="0") int page){return service.moderation(p.getName(),page);}
 @PostMapping("/admin/companies/{id}") public Object reviewCompany(Principal p,@PathVariable long id,@Valid @RequestBody Review r){service.reviewCompany(p.getName(),id,r);return ok();}
 @PostMapping("/admin/jobs/{id}") public Object reviewJob(Principal p,@PathVariable long id,@Valid @RequestBody Review r){service.reviewJob(p.getName(),id,r);return ok();}
 @PostMapping("/admin/reports/{id}/resolve") public Object resolve(Principal p,@PathVariable long id){service.resolveReport(p.getName(),id);return ok();}
 @PatchMapping("/admin/users/{id}") public Object enable(Principal p,@PathVariable String id,@Valid @RequestBody Enabled r){service.enableUser(p.getName(),id,r.enabled());return ok();}
 private ResponseEntity<byte[]> pdf(byte[] data,long id){if(data==null)throw new com.jobconnect.common.ApiException(HttpStatus.NOT_FOUND,"FILE_NOT_FOUND","CV này không có tệp PDF đính kèm.");return ResponseEntity.ok().contentType(MediaType.APPLICATION_PDF).header(HttpHeaders.CONTENT_DISPOSITION,"attachment; filename=CV-"+id+".pdf").header("X-Content-Type-Options","nosniff").body(data);}
}
