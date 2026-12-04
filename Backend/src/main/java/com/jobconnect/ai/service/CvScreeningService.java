package com.jobconnect.ai.service;
import com.jobconnect.ai.dto.CvScreeningResponse;
import com.jobconnect.applications.repository.ApplicationRepository;
import com.jobconnect.auth.entity.*;
import com.jobconnect.auth.repository.UserAccountRepository;
import com.jobconnect.candidate.repository.CandidateProfileRepository;
import com.jobconnect.common.ApiException;
import java.util.*;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
@Service
public class CvScreeningService {
    private final ApplicationRepository applications; private final UserAccountRepository users; private final CandidateProfileRepository profiles;
    public CvScreeningService(ApplicationRepository applications, UserAccountRepository users, CandidateProfileRepository profiles) { this.applications = applications; this.users = users; this.profiles = profiles; }
    @Transactional(readOnly = true)
    public CvScreeningResponse screen(String email, Long applicationId) {
        var employer = users.findByEmail(email.trim().toLowerCase(Locale.ROOT)).filter(u -> u.getStatus() == AccountStatus.ACTIVE && u.getAccountType() == AccountType.EMPLOYER).orElseThrow(() -> new ApiException(HttpStatus.FORBIDDEN, "ACCESS_DENIED", "Chỉ nhà tuyển dụng mới có thể sàng lọc CV."));
        var application = applications.findByIdAndJob_Company_Owner_Id(applicationId, employer.getId()).orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "APPLICATION_NOT_FOUND", "Không tìm thấy đơn ứng tuyển."));
        var required = application.getJob().getSkills().stream().map(this::normalize).filter(s -> !s.isBlank()).distinct().toList();
        var candidateSkills = profiles.findByUser_Id(application.getCandidate().getId()).map(p -> terms(p.getSkills())).orElse(Set.of());
        var matched = required.stream().filter(candidateSkills::contains).toList(); var missing = required.stream().filter(s -> !candidateSkills.contains(s)).toList(); int score = required.isEmpty() ? 0 : matched.size() * 100 / required.size();
        return new CvScreeningResponse(applicationId, application.getCandidate().getFullName(), application.getJob().getTitle(), score, matched, missing, score >= 70 ? "Nên mời phỏng vấn" : score >= 40 ? "Cần xem xét thêm" : "Chưa phù hợp");
    }
    private Set<String> terms(String raw) { if (raw == null) return Set.of(); var result = new HashSet<String>(); for (var value : raw.split(",")) result.add(normalize(value)); return result; }
    private String normalize(String value) { return value == null ? "" : value.trim().toLowerCase(Locale.ROOT); }
}
