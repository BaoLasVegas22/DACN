package com.jobconnect.jobs.service;

import com.jobconnect.auth.entity.AccountStatus;
import com.jobconnect.auth.entity.AccountType;
import com.jobconnect.auth.repository.UserAccountRepository;
import com.jobconnect.common.ApiException;
import com.jobconnect.jobs.dto.*;
import com.jobconnect.jobs.entity.*;
import com.jobconnect.jobs.repository.*;
import jakarta.persistence.criteria.JoinType;
import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class JobCatalogService {
    private final JobPostingRepository jobs;
    private final CompanyRepository companies;
    private final SavedJobRepository saved;
    private final UserAccountRepository users;
    private final Clock clock;

    public JobCatalogService(JobPostingRepository jobs, CompanyRepository companies, SavedJobRepository saved,
            UserAccountRepository users, Clock clock) {
        this.jobs = jobs; this.companies = companies; this.saved = saved; this.users = users; this.clock = clock;
    }

    public HomeResponse home() {
        Instant now = clock.instant();
        var categories = List.of(
                category("Lập trình Java", "Java", "code", now),
                category("Phát triển Frontend", "React", "grid", now),
                category("DevOps & Hạ tầng", "DevOps", "sliders", now),
                category("Phát triển Backend", "Spring Boot", "file", now));
        var featured = jobs.findAll(active(now), PageRequest.of(0, 6,
                Sort.by(Sort.Order.desc("featured"), Sort.Order.desc("createdAt"), Sort.Order.desc("id"))));
        return new HomeResponse(new HomeResponse.Stats(jobs.count(active(now)), jobs.countActiveCompanies(now)),
                companies.findHiringCompanies(now, PageRequest.of(0, 6)).stream().map(this::company).toList(),
                featured.stream().map(this::summary).toList(), categories, jobs.findActiveLocations(now));
    }

    public JobFiltersResponse filters() {
        Instant now = clock.instant();
        return new JobFiltersResponse(jobs.findActiveLocations(now), jobs.findPopularSkills(now, PageRequest.of(0, 6)));
    }

    public JobResponse.Page search(String keyword, String location, Long companyId, int page, int size, String experience, String sort) {
        String query = clean(keyword, 200, "q");
        String city = clean(location, 100, "location");
        String level = clean(experience, 10, "experience");
        String order = clean(sort, 10, "sort");
        if (page < 0 || page > 10000 || size < 1 || size > 20 || (companyId != null && companyId < 1)) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "INVALID_PARAMETERS", "Tham số tìm kiếm không hợp lệ.");
        }
        if (!List.of("", "junior", "mid", "senior").contains(level) || !List.of("newest", "salary").contains(order)) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "INVALID_PARAMETERS", "Kinh nghiệm hoặc cách sắp xếp không hợp lệ.");
        }
        Specification<JobPosting> filter = active(clock.instant()).and(matches(query));
        if (!city.isEmpty()) filter = filter.and((root, criteria, builder) -> builder.equal(root.get("location"), city));
        if (companyId != null) filter = filter.and((root, criteria, builder) -> builder.equal(root.get("company").get("id"), companyId));
        if (!level.isEmpty()) filter = filter.and((root, criteria, builder) -> switch (level) {
            case "junior" -> builder.lessThan(root.get("experienceYears"), 2);
            case "mid" -> builder.between(root.get("experienceYears"), 2, 3);
            default -> builder.greaterThanOrEqualTo(root.get("experienceYears"), 4);
        });
        Sort ordering = Sort.by(Sort.Order.desc("createdAt"), Sort.Order.desc("id"));
        if (order.equals("salary")) ordering = Sort.by(Sort.Order.desc("salaryForSorting")).and(ordering);
        var result = jobs.findAll(filter, PageRequest.of(page, size, ordering));
        return new JobResponse.Page(result.stream().map(this::summary).toList(), result.getTotalElements(), result.getTotalPages(), page, size);
    }

    public JobResponse.Detail detail(Long id) {
        var job = requireActive(id);
        return new JobResponse.Detail(summary(job), job.getDescription(), job.getRequirements(), job.getBenefits(), job.isPublished());
    }

    public List<Long> savedIds(String email) { return saved.findJobIds(candidateId(email)); }

    @Transactional
    public void save(String email, Long jobId) {
        String userId = candidateId(email);
        requireActive(jobId);
        saved.saveOnce(userId, jobId);
    }

    @Transactional
    public void unsave(String email, Long jobId) {
        if (jobId < 1) throw new ApiException(HttpStatus.BAD_REQUEST, "INVALID_PARAMETERS", "Mã việc làm không hợp lệ.");
        saved.remove(candidateId(email), jobId);
    }

    private String candidateId(String email) {
        var user = users.findByEmail(email).filter(value -> value.getStatus() == AccountStatus.ACTIVE)
                .orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "AUTHENTICATION_REQUIRED", "Vui lòng đăng nhập."));
        if (user.getAccountType() != AccountType.CANDIDATE) {
            throw new ApiException(HttpStatus.FORBIDDEN, "ACCESS_DENIED", "Chỉ tài khoản ứng viên có thể lưu việc làm.");
        }
        return user.getId();
    }

    private JobPosting requireActive(Long id) {
        return jobs.findOne(active(clock.instant()).and((root, query, builder) -> builder.equal(root.get("id"), id)))
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "JOB_NOT_FOUND", "Việc làm không còn được tuyển hoặc không tồn tại."));
    }

    private HomeResponse.Category category(String name, String keyword, String icon, Instant now) {
        // These are the mockup's search shortcuts; counts use the same search predicate as the results.
        return new HomeResponse.Category(name, keyword, icon, jobs.count(active(now).and(matches(keyword))));
    }

    private Specification<JobPosting> active(Instant now) {
        return (root, query, builder) -> builder.and(builder.isTrue(root.get("published")),
                builder.or(builder.isNull(root.get("expiresAt")), builder.greaterThan(root.get("expiresAt"), now)));
    }

    private Specification<JobPosting> matches(String keyword) {
        if (keyword.isEmpty()) return (root, query, builder) -> builder.conjunction();
        String escaped = keyword.toLowerCase(Locale.ROOT).replace("!", "!!").replace("%", "!%").replace("_", "!_");
        String pattern = "%" + escaped + "%";
        return (root, query, builder) -> {
            var skillQuery = query.subquery(Long.class);
            var skillJob = skillQuery.from(JobPosting.class);
            var skills = skillJob.join("skills", JoinType.INNER);
            skillQuery.select(skillJob.get("id")).where(builder.equal(skillJob.get("id"), root.get("id")),
                    builder.like(builder.lower(skills.as(String.class)), pattern, '!'));
            return builder.or(builder.like(builder.lower(root.get("title")), pattern, '!'),
                    builder.like(builder.lower(root.get("company").get("name")), pattern, '!'), builder.exists(skillQuery));
        };
    }

    private String clean(String value, int max, String field) {
        String result = value == null ? "" : value.trim();
        if (result.length() > max) throw new ApiException(HttpStatus.BAD_REQUEST, "INVALID_PARAMETERS", "Nội dung tìm kiếm quá dài.",
                Map.of(field, "Vui lòng nhập tối đa " + max + " ký tự."));
        return result;
    }

    private JobResponse.CompanySummary company(Company value) {
        return new JobResponse.CompanySummary(value.getId(), value.getName(), value.getLogoText());
    }

    private JobResponse summary(JobPosting job) {
        return new JobResponse(job.getId(), job.getTitle(), company(job.getCompany()), job.getLocation(), job.getEmploymentType(),
                job.getSalaryMin(), job.getSalaryMax(), job.getExperienceYears(), List.copyOf(job.getSkills()), job.getCreatedAt(), job.getExpiresAt());
    }
}
