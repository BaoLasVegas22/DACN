package com.jobconnect.admin.service;
import com.jobconnect.admin.dto.AdminJobResponse;
import com.jobconnect.common.ApiException;
import com.jobconnect.jobs.entity.JobPosting;
import com.jobconnect.jobs.repository.JobPostingRepository;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
@Service
public class AdminModerationService {
    private final JobPostingRepository jobs; private final AuditLogService audit;
    public AdminModerationService(JobPostingRepository jobs, AuditLogService audit) { this.jobs = jobs; this.audit = audit; }
    @Transactional(readOnly = true) public List<AdminJobResponse> jobs() { return jobs.findAll().stream().map(this::response).toList(); }
    @Transactional public AdminJobResponse publish(String actor, Long id, boolean value) { var job = jobs.findById(id).orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "JOB_NOT_FOUND", "Không tìm thấy tin tuyển dụng.")); job.setPublished(value); audit.record(actor, value ? "PUBLISH_JOB" : "HIDE_JOB", "JOB", id.toString(), job.getTitle()); return response(job); }
    private AdminJobResponse response(JobPosting j) { return new AdminJobResponse(j.getId(), j.getTitle(), j.getCompany().getName(), j.getLocation(), j.isPublished(), j.getCreatedAt()); }
}
