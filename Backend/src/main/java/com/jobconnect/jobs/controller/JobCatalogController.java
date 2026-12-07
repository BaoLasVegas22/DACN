package com.jobconnect.jobs.controller;

import com.jobconnect.jobs.dto.*;
import com.jobconnect.jobs.service.JobCatalogService;
import java.security.Principal;
import java.util.List;
import java.util.Map;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api")
public class JobCatalogController {
    private final JobCatalogService catalog;
    public JobCatalogController(JobCatalogService catalog) { this.catalog = catalog; }

    @GetMapping("/home") public HomeResponse home() { return catalog.home(); }

    @GetMapping("/jobs")
    public JobResponse.Page jobs(@RequestParam(defaultValue = "") String q, @RequestParam(defaultValue = "") String location,
            @RequestParam(required = false) Long company, @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "6") int size, @RequestParam(defaultValue = "") String experience,
            @RequestParam(defaultValue = "newest") String sort,
            @RequestParam(defaultValue="") String category, @RequestParam(defaultValue="") String level,
            @RequestParam(defaultValue="") String workMode, @RequestParam(defaultValue="") String employmentType,
            @RequestParam(required=false) Long salaryMin, @RequestParam(required=false) Long salaryMax) {
        return catalog.search(q, location, company, page, size, experience, sort, category, level, workMode, employmentType, salaryMin, salaryMax);
    }

    @GetMapping("/companies/{id}") public Object company(@PathVariable long id) { return catalog.companyDetail(id); }

    @GetMapping("/jobs/filters") public JobFiltersResponse filters() { return catalog.filters(); }

    @GetMapping("/jobs/saved") public List<Long> saved(Principal principal) { return catalog.savedIds(principal.getName()); }

    @GetMapping("/jobs/{id}") public JobResponse.Detail detail(@PathVariable Long id) { return catalog.detail(id); }

    @PutMapping("/jobs/{id}/saved")
    public Map<String, String> save(@PathVariable Long id, Principal principal) {
        catalog.save(principal.getName(), id);
        return Map.of("message", "Đã lưu việc làm.");
    }

    @DeleteMapping("/jobs/{id}/saved")
    public Map<String, String> unsave(@PathVariable Long id, Principal principal) {
        catalog.unsave(principal.getName(), id);
        return Map.of("message", "Đã bỏ lưu việc làm.");
    }
}
