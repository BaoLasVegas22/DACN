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
    private final com.jobconnect.recruitment.repository.RecruitmentRepository catalog;

    public JobCatalogService(JobPostingRepository jobs, CompanyRepository companies, SavedJobRepository saved,
            UserAccountRepository users, Clock clock, com.jobconnect.recruitment.repository.RecruitmentRepository catalog) {
        this.jobs = jobs; this.companies = companies; this.saved = saved; this.users = users; this.clock = clock; this.catalog=catalog;
    }

    public HomeResponse home() {
        Instant now = clock.instant();
        var categories = catalog.list("SELECT c.code,c.name,COUNT(j.id) AS jobCount FROM job_categories c LEFT JOIN job_postings j ON j.category_code=c.code AND j.published=TRUE AND (j.expires_at IS NULL OR j.expires_at>?) GROUP BY c.code,c.name,c.active HAVING c.active=TRUE OR COUNT(j.id)>0 ORDER BY c.name", java.sql.Timestamp.from(now)).stream()
                .map(row -> new HomeResponse.Category((String)row.get("name"), "", "file",((Number)row.get("jobCount")).longValue(), (String)row.get("code"))).toList();
        var featured = jobs.findAll(active(now), PageRequest.of(0, 6,
                Sort.by(Sort.Order.desc("featured"), Sort.Order.desc("createdAt"), Sort.Order.desc("id"))));
        return new HomeResponse(new HomeResponse.Stats(jobs.count(active(now)), jobs.countActiveCompanies(now)),
                companies.findHiringCompanies(now, PageRequest.of(0, 6)).stream().map(this::company).toList(),
                featured.stream().map(this::summary).toList(), categories, jobs.findActiveLocations(now));
    }

    public JobFiltersResponse filters() {
        Instant now = clock.instant();
        var skills = java.util.stream.Stream.concat(jobs.findPopularSkills(now, PageRequest.of(0, 12)).stream(),
                catalog.list("SELECT name FROM recruitment_skills WHERE active=TRUE ORDER BY name").stream().map(row -> (String)row.get("name"))).distinct().toList();
        return new JobFiltersResponse(jobs.findActiveLocations(now), skills,
                catalog.list("SELECT c.code,c.name,c.active FROM job_categories c WHERE c.active=TRUE OR EXISTS(SELECT 1 FROM job_postings j WHERE j.category_code=c.code AND j.published=TRUE AND (j.expires_at IS NULL OR j.expires_at>?)) ORDER BY c.name",java.sql.Timestamp.from(now)),
                List.of("entry","staff","senior","manager","director"), List.of("onsite","hybrid","remote"),
                List.of("Toàn thời gian","Bán thời gian","Thực tập","Thời vụ","Hợp đồng"));
    }

    public JobResponse.Page search(String keyword, String location, Long companyId, int page, int size, String experience, String sort, String category, String jobLevel, String workMode, String employmentType, Long salaryMin, Long salaryMax) {
        String query = clean(keyword, 200, "q");
        String city = clean(location, 100, "location");
        String level = clean(experience, 10, "experience");
        String order = clean(sort, 10, "sort");
        if (page < 0 || page > 10000 || size < 1 || size > 20 || (companyId != null && companyId < 1)) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "INVALID_PARAMETERS", "Tham số tìm kiếm không hợp lệ.");
        }
        if (!List.of("", "none", "junior", "mid", "senior").contains(level) || !List.of("newest", "salary").contains(order)) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "INVALID_PARAMETERS", "Kinh nghiệm hoặc cách sắp xếp không hợp lệ.");
        }
        Specification<JobPosting> filter = active(clock.instant()).and(matches(query));
        if (!city.isEmpty()) filter = filter.and((root, criteria, builder) -> builder.equal(root.get("location"), city));
        if (companyId != null) filter = filter.and((root, criteria, builder) -> builder.equal(root.get("company").get("id"), companyId));
        if (!level.isEmpty()) filter = filter.and((root, criteria, builder) -> switch (level) {
            case "none" -> builder.equal(root.get("experienceYears"), 0);
            case "junior" -> builder.lessThan(root.get("experienceYears"), 2);
            case "mid" -> builder.between(root.get("experienceYears"), 2, 3);
            default -> builder.greaterThanOrEqualTo(root.get("experienceYears"), 4);
        });
        String cat=clean(category,40,"category"), jl=clean(jobLevel,30,"level"), mode=clean(workMode,20,"workMode"), type=clean(employmentType,60,"employmentType");
        if ((!cat.isEmpty() && catalog.find("SELECT code FROM job_categories WHERE code=?",cat).isEmpty()) ||
            !List.of("","entry","staff","senior","manager","director").contains(jl) ||
            !List.of("","onsite","hybrid","remote").contains(mode) ||
            !List.of("","Toàn thời gian","Bán thời gian","Thực tập","Thời vụ","Hợp đồng").contains(type) ||
            (salaryMin!=null && (salaryMin<0||salaryMin>10000000000L)) || (salaryMax!=null&&(salaryMax<0||salaryMax>10000000000L)) ||
            (salaryMin!=null&&salaryMax!=null&&salaryMin>salaryMax)) throw new ApiException(HttpStatus.BAD_REQUEST,"INVALID_PARAMETERS","Bộ lọc ngành nghề hoặc mức lương không hợp lệ.");
        if(!cat.isEmpty())filter=filter.and((root,q,b)->b.equal(root.get("category"),cat));
        if(!jl.isEmpty())filter=filter.and((root,q,b)->b.equal(root.get("level"),jl));
        if(!mode.isEmpty())filter=filter.and((root,q,b)->b.equal(root.get("workMode"),mode));
        if(!type.isEmpty())filter=filter.and((root,q,b)->b.equal(root.get("employmentType"),type));
        if(salaryMin!=null)filter=filter.and((root,q,b)->b.ge(b.coalesce(root.<Long>get("salaryMax"),root.<Long>get("salaryMin")),salaryMin));
        if(salaryMax!=null)filter=filter.and((root,q,b)->b.le(b.coalesce(root.<Long>get("salaryMin"),root.<Long>get("salaryMax")),salaryMax));
        Sort ordering = Sort.by(Sort.Order.desc("createdAt"), Sort.Order.desc("id"));
        if (order.equals("salary")) ordering = Sort.by(Sort.Order.desc("salaryForSorting")).and(ordering);
        var result = jobs.findAll(filter, PageRequest.of(page, size, ordering));
        return new JobResponse.Page(result.stream().map(this::summary).toList(), result.getTotalElements(), result.getTotalPages(), page, size);
    }

    public JobResponse.Detail detail(Long id) {
        var job = requireActive(id);
        return new JobResponse.Detail(summary(job), job.getDescription(), job.getRequirements(), job.getBenefits(), job.isPublished());
    }

    public Map<String,Object> companyDetail(long id) {
        var company=catalog.find("SELECT id,name,logo_text AS logoText,industry,size,address,website,COALESCE(introduction,'') AS introduction,verified FROM companies WHERE id=? AND (registration_number IS NULL OR verified=TRUE OR EXISTS(SELECT 1 FROM app_users u WHERE u.id=companies.owner_id AND u.email_verified_at IS NOT NULL))",id)
                .orElseThrow(()->new ApiException(HttpStatus.NOT_FOUND,"COMPANY_NOT_FOUND","Không tìm thấy doanh nghiệp."));
        return Map.of("company",company,"jobs",search("","",id,0,20,"","newest","","","","",null,null));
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
                job.getSalaryMin(), job.getSalaryMax(), job.getExperienceYears(), List.copyOf(job.getSkills()), job.getCreatedAt(), job.getExpiresAt(),job.getCategory(),job.getLevel(),job.getWorkMode(),job.isCvRequired());
    }
}
