package com.jobconnect.candidate.controller;

import com.jobconnect.candidate.dto.*;
import com.jobconnect.candidate.service.CandidateProfileService;
import jakarta.validation.Valid;
import java.security.Principal;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;

@RestController
@RequestMapping("/api/candidate")
public class CandidateProfileController {
    private final CandidateProfileService service;
    public CandidateProfileController(CandidateProfileService service) { this.service = service; }
    @GetMapping("/profile") public CandidateProfileResponse profile(Principal principal) { return service.profile(principal.getName()); }
    @PutMapping("/profile") public CandidateProfileResponse saveProfile(@Valid @RequestBody CandidateProfileRequest request, Principal principal) { return service.saveProfile(principal.getName(), request); }
    @GetMapping("/cvs") public List<CandidateCvResponse> cvs(Principal principal) { return service.cvs(principal.getName()); }
    @PostMapping("/cvs") @ResponseStatus(HttpStatus.CREATED) public CandidateCvResponse addCv(@Valid @RequestBody CandidateCvRequest request, Principal principal) { return service.addCv(principal.getName(), request); }
    @PostMapping(value = "/cvs/upload", consumes = MediaType.MULTIPART_FORM_DATA_VALUE) @ResponseStatus(HttpStatus.CREATED) public CandidateCvResponse uploadCv(@RequestPart("file") org.springframework.web.multipart.MultipartFile file, Principal principal) { return service.uploadCv(principal.getName(), file); }
    @GetMapping("/cvs/{id}/download") public ResponseEntity<Resource> downloadCv(@PathVariable Long id, Principal principal) { var resource = service.downloadCv(principal.getName(), id); return ResponseEntity.ok().header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"CV.pdf\"").contentType(MediaType.APPLICATION_OCTET_STREAM).body(resource); }
    @DeleteMapping("/cvs/{id}") @ResponseStatus(HttpStatus.NO_CONTENT) public void deleteCv(@PathVariable Long id, Principal principal) { service.deleteCv(principal.getName(), id); }
    @PutMapping("/cvs/{id}/default") public CandidateCvResponse setDefault(@PathVariable Long id, Principal principal) { return service.setDefaultCv(principal.getName(), id); }
}
