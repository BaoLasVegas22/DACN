package com.jobconnect.applications.service;

import com.jobconnect.applications.dto.*;
import com.jobconnect.applications.entity.Application;
import com.jobconnect.applications.entity.ApplicationStatus;
import com.jobconnect.applications.repository.ApplicationRepository;
import com.jobconnect.auth.entity.AccountStatus;
import com.jobconnect.auth.entity.AccountType;
import com.jobconnect.auth.repository.UserAccountRepository;
import com.jobconnect.common.ApiException;
import com.jobconnect.jobs.entity.JobPosting;
import com.jobconnect.jobs.repository.JobPostingRepository;
import java.time.Clock;
import java.util.List;
import java.util.Locale;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ApplicationService {
    private final ApplicationRepository applications;
    private final UserAccountRepository users;
    private final JobPostingRepository jobs;
    private final Clock clock;

    public ApplicationService(ApplicationRepository applications, UserAccountRepository users,
            JobPostingRepository jobs, Clock clock) {
        this.applications = applications;
        this.users = users;
        this.jobs = jobs;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public List<ApplicationResponse> mine(String email) {
        var candidate = requireUser(email, AccountType.CANDIDATE);
        return applications.findByCandidate_IdOrderByCreatedAtDesc(candidate.getId()).stream().map(this::response).toList();
    }

    @Transactional
    public ApplicationResponse apply(String email, Long jobId, ApplicationRequest request) {
        var candidate = requireUser(email, AccountType.CANDIDATE);
        JobPosting job = jobs.findById(jobId).filter(this::isActive).orElseThrow(() ->
                new ApiException(HttpStatus.NOT_FOUND, "JOB_NOT_FOUND", "Việc làm không còn được tuyển hoặc không tồn tại."));
        if (applications.existsByCandidate_IdAndJob_Id(candidate.getId(), jobId)) {
            throw new ApiException(HttpStatus.CONFLICT, "APPLICATION_ALREADY_EXISTS", "Bạn đã ứng tuyển công việc này.");
        }
        try {
            var value = applications.saveAndFlush(new Application(candidate, job, clean(request.coverLetter()), clean(request.resumeUrl()), clock.instant()));
            return response(value);
        } catch (DataIntegrityViolationException error) {
            throw new ApiException(HttpStatus.CONFLICT, "APPLICATION_ALREADY_EXISTS", "Bạn đã ứng tuyển công việc này.");
        }
    }

    @Transactional
    public void withdraw(String email, Long id) {
        var candidate = requireUser(email, AccountType.CANDIDATE);
        var application = applications.findByIdAndCandidate_Id(id, candidate.getId()).orElseThrow(this::notFound);
        application.withdraw(clock.instant());
    }

    @Transactional(readOnly = true)
    public List<ApplicationResponse> employerApplications(String email) {
        var employer = requireUser(email, AccountType.EMPLOYER);
        return applications.findByJob_Company_Owner_IdOrderByCreatedAtDesc(employer.getId()).stream().map(this::response).toList();
    }

    @Transactional
    public ApplicationResponse updateStatus(String email, Long id, ApplicationStatus next) {
        var employer = requireUser(email, AccountType.EMPLOYER);
        var application = applications.findByIdAndJob_Company_Owner_Id(id, employer.getId()).orElseThrow(this::notFound);
        if (next == ApplicationStatus.SUBMITTED || next == ApplicationStatus.WITHDRAWN) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "INVALID_APPLICATION_STATUS", "Trạng thái này không thể được đặt bởi nhà tuyển dụng.");
        }
        application.changeStatus(next, clock.instant());
        return response(application);
    }

    private boolean isActive(JobPosting job) {
        return job.isPublished() && (job.getExpiresAt() == null || job.getExpiresAt().isAfter(clock.instant()));
    }

    private com.jobconnect.auth.entity.UserAccount requireUser(String email, AccountType type) {
        var user = users.findByEmail(email.trim().toLowerCase(Locale.ROOT))
                .filter(value -> value.getStatus() == AccountStatus.ACTIVE).orElseThrow(() ->
                        new ApiException(HttpStatus.UNAUTHORIZED, "AUTHENTICATION_REQUIRED", "Vui lòng đăng nhập."));
        if (user.getAccountType() != type) throw new ApiException(HttpStatus.FORBIDDEN, "ACCESS_DENIED", "Bạn không có quyền thực hiện thao tác này.");
        return user;
    }

    private ApplicationResponse response(Application value) {
        var job = value.getJob();
        var candidate = value.getCandidate();
        return new ApplicationResponse(value.getId(), job.getId(), job.getTitle(), job.getCompany().getName(),
                candidate.getFullName(), candidate.getEmail(), value.getStatus(), value.getCoverLetter(), value.getResumeUrl(),
                value.getCreatedAt(), value.getUpdatedAt());
    }

    private ApiException notFound() {
        return new ApiException(HttpStatus.NOT_FOUND, "APPLICATION_NOT_FOUND", "Đơn ứng tuyển không tồn tại.");
    }

    private String clean(String value) { return value == null ? null : value.trim(); }
}
