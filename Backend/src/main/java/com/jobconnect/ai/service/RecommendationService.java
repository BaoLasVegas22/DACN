package com.jobconnect.ai.service;
import com.jobconnect.ai.dto.JobRecommendationResponse;
import com.jobconnect.auth.entity.*;
import com.jobconnect.auth.repository.UserAccountRepository;
import com.jobconnect.candidate.repository.CandidateProfileRepository;
import com.jobconnect.common.ApiException;
import com.jobconnect.jobs.entity.JobPosting;
import com.jobconnect.jobs.repository.JobPostingRepository;
import java.time.Clock;
import java.time.Instant;
import java.util.*;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
@Service
public class RecommendationService {
    private final UserAccountRepository users; private final CandidateProfileRepository profiles; private final JobPostingRepository jobs; private final Clock clock;
    public RecommendationService(UserAccountRepository users, CandidateProfileRepository profiles, JobPostingRepository jobs, Clock clock) { this.users = users; this.profiles = profiles; this.jobs = jobs; this.clock = clock; }
    @Transactional(readOnly = true) public List<JobRecommendationResponse> recommend(String email) {
        var user = users.findByEmail(email.trim().toLowerCase(Locale.ROOT)).filter(u -> u.getStatus() == AccountStatus.ACTIVE && u.getAccountType() == AccountType.CANDIDATE).orElseThrow(() -> new ApiException(HttpStatus.FORBIDDEN, "ACCESS_DENIED", "Chỉ ứng viên mới có thể xem gợi ý."));
        var skills = profiles.findByUser_Id(user.getId()).map(p -> terms(p.getSkills())).orElse(Set.of());
        return jobs.findAll().stream().filter(j -> j.isPublished() && (j.getExpiresAt() == null || j.getExpiresAt().isAfter(Instant.now(clock)))).map(j -> score(j, skills)).sorted(Comparator.comparingInt(JobRecommendationResponse::matchScore).reversed()).limit(12).toList();
    }
    private JobRecommendationResponse score(JobPosting job, Set<String> skills) { var matched = job.getSkills().stream().filter(s -> skills.contains(s.toLowerCase(Locale.ROOT).trim())).distinct().toList(); int score = job.getSkills().isEmpty() ? 0 : Math.min(100, matched.size() * 100 / job.getSkills().size()); return new JobRecommendationResponse(job.getId(), job.getTitle(), job.getCompany().getName(), job.getLocation(), score, matched); }
    private Set<String> terms(String raw) { if (raw == null) return Set.of(); var result = new HashSet<String>(); for (var value : raw.split(",")) if (!value.isBlank()) result.add(value.trim().toLowerCase(Locale.ROOT)); return result; }
}
