package com.jobconnect.interviews.service;

import com.jobconnect.applications.entity.ApplicationStatus;
import com.jobconnect.applications.repository.ApplicationRepository;
import com.jobconnect.auth.entity.AccountStatus;
import com.jobconnect.auth.entity.AccountType;
import com.jobconnect.auth.repository.UserAccountRepository;
import com.jobconnect.common.ApiException;
import com.jobconnect.interviews.dto.*;
import com.jobconnect.interviews.entity.*;
import com.jobconnect.interviews.repository.InterviewRepository;
import java.time.Clock;
import java.util.List;
import java.util.Locale;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class InterviewService {
    private final InterviewRepository interviews;
    private final ApplicationRepository applications;
    private final UserAccountRepository users;
    private final Clock clock;

    public InterviewService(InterviewRepository interviews, ApplicationRepository applications, UserAccountRepository users, Clock clock) {
        this.interviews = interviews; this.applications = applications; this.users = users; this.clock = clock;
    }
    @Transactional(readOnly = true) public List<InterviewResponse> mine(String email) { return interviews.findByApplication_Candidate_IdOrderByScheduledAtAsc(user(email, AccountType.CANDIDATE).getId()).stream().map(this::response).toList(); }
    @Transactional(readOnly = true) public List<InterviewResponse> employer(String email) { return interviews.findByApplication_Job_Company_Owner_IdOrderByScheduledAtAsc(user(email, AccountType.EMPLOYER).getId()).stream().map(this::response).toList(); }
    @Transactional public InterviewResponse create(String email, Long applicationId, InterviewRequest request) {
        var owner = user(email, AccountType.EMPLOYER);
        var application = applications.findByIdAndJob_Company_Owner_Id(applicationId, owner.getId()).orElseThrow(this::notFound);
        if (application.getStatus() == ApplicationStatus.WITHDRAWN || application.getStatus() == ApplicationStatus.REJECTED) throw new ApiException(HttpStatus.CONFLICT, "APPLICATION_NOT_ACTIVE", "Đơn ứng tuyển không còn hoạt động.");
        application.changeStatus(ApplicationStatus.INTERVIEW, clock.instant());
        return response(interviews.save(new Interview(application, request.scheduledAt(), request.mode().trim(), clean(request.location()), clean(request.note()), clock.instant())));
    }
    @Transactional public InterviewResponse updateStatus(String email, Long id, InterviewStatus next) {
        var candidate = user(email, AccountType.CANDIDATE);
        var interview = interviews.findByIdAndApplication_Candidate_Id(id, candidate.getId()).orElseThrow(this::notFound);
        if (next != InterviewStatus.CONFIRMED && next != InterviewStatus.DECLINED) throw new ApiException(HttpStatus.BAD_REQUEST, "INVALID_INTERVIEW_STATUS", "Ứng viên chỉ có thể xác nhận hoặc từ chối lời mời.");
        interview.changeStatus(next, clock.instant()); return response(interview);
    }
    @Transactional public void cancel(String email, Long id) { var owner = user(email, AccountType.EMPLOYER); var interview = interviews.findByIdAndApplication_Job_Company_Owner_Id(id, owner.getId()).orElseThrow(this::notFound); interview.changeStatus(InterviewStatus.CANCELLED, clock.instant()); }
    private com.jobconnect.auth.entity.UserAccount user(String email, AccountType type) { var value = users.findByEmail(email.trim().toLowerCase(Locale.ROOT)).filter(item -> item.getStatus() == AccountStatus.ACTIVE).orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "AUTHENTICATION_REQUIRED", "Vui lòng đăng nhập.")); if (value.getAccountType() != type) throw new ApiException(HttpStatus.FORBIDDEN, "ACCESS_DENIED", "Bạn không có quyền thực hiện thao tác này."); return value; }
    private InterviewResponse response(Interview value) { var application = value.getApplication(); var job = application.getJob(); var candidate = application.getCandidate(); return new InterviewResponse(value.getId(), application.getId(), job.getId(), job.getTitle(), job.getCompany().getName(), candidate.getFullName(), candidate.getEmail(), value.getScheduledAt(), value.getMode(), value.getLocation(), value.getNote(), value.getStatus()); }
    private String clean(String value) { return value == null ? null : value.trim(); }
    private ApiException notFound() { return new ApiException(HttpStatus.NOT_FOUND, "INTERVIEW_NOT_FOUND", "Không tìm thấy lịch phỏng vấn."); }
}
