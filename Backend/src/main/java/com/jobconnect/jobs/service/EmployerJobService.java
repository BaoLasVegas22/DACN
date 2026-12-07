package com.jobconnect.jobs.service;

import com.jobconnect.auth.entity.AccountStatus;
import com.jobconnect.auth.entity.AccountType;
import com.jobconnect.auth.repository.UserAccountRepository;
import com.jobconnect.common.ApiException;
import com.jobconnect.jobs.dto.*;
import com.jobconnect.jobs.entity.*;
import com.jobconnect.jobs.repository.*;
import java.time.Clock;
import java.util.List;
import java.util.Locale;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class EmployerJobService {
    private final UserAccountRepository users;
    private final CompanyRepository companies;
    private final JobPostingRepository jobs;
    private final Clock clock;

    public EmployerJobService(UserAccountRepository users, CompanyRepository companies, JobPostingRepository jobs, Clock clock) {
        this.users = users; this.companies = companies; this.jobs = jobs; this.clock = clock;
    }

    @Transactional(readOnly = true)
    public CompanyProfileResponse company(String email) {
        var owner = employer(email);
        return companies.findByOwner_Id(owner.getId()).map(this::companyResponse).orElse(null);
    }

    @Transactional
    public CompanyProfileResponse saveCompany(String email, CompanyRequest request) {
        var owner = employer(email);
        var company = companies.findByOwner_Id(owner.getId()).orElseGet(() -> new Company(owner, clean(request.name()), clean(request.logoText())));
        company.update(clean(request.name()), clean(request.logoText()), clean(request.description()), clean(request.location()), clean(request.website()), clean(request.companySize()));
        return companyResponse(companies.save(company));
    }

    @Transactional(readOnly = true)
    public List<JobResponse.Detail> jobs(String email) {
        var owner = employer(email);
        return jobs.findAll().stream().filter(job -> job.getCompany().getOwner() != null && owner.getId().equals(job.getCompany().getOwner().getId()))
                .map(this::detail).toList();
    }

    @Transactional
    public JobResponse.Detail createJob(String email, JobPostingRequest request) {
        var company = requireCompany(email);
        validateSalary(request);
        return detail(jobs.save(new JobPosting(company, clean(request.title()), clean(request.location()), clean(request.employmentType()), request.salaryMin(), request.salaryMax(),
                request.experienceYears(), request.description().trim(), request.requirements().trim(), request.benefits().trim(), request.published(), request.expiresAt(), cleanSkills(request.skills()), clock.instant())));
    }

    @Transactional
    public JobResponse.Detail updateJob(String email, Long id, JobPostingRequest request) {
        var job = ownedJob(email, id);
        validateSalary(request);
        job.update(clean(request.title()), clean(request.location()), clean(request.employmentType()), request.salaryMin(), request.salaryMax(), request.experienceYears(),
                request.description().trim(), request.requirements().trim(), request.benefits().trim(), request.published(), request.expiresAt(), cleanSkills(request.skills()));
        return detail(job);
    }

    @Transactional
    public void deleteJob(String email, Long id) { jobs.delete(ownedJob(email, id)); }

    private Company requireCompany(String email) { return companies.findByOwner_Id(employer(email).getId()).orElseThrow(() -> new ApiException(HttpStatus.CONFLICT, "COMPANY_REQUIRED", "Vui lòng tạo hồ sơ công ty trước.")); }
    private JobPosting ownedJob(String email, Long id) {
        var owner = employer(email);
        return jobs.findById(id).filter(job -> job.getCompany().getOwner() != null && owner.getId().equals(job.getCompany().getOwner().getId()))
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "JOB_NOT_FOUND", "Không tìm thấy tin tuyển dụng."));
    }
    private com.jobconnect.auth.entity.UserAccount employer(String email) {
        var user = users.findByEmail(email.trim().toLowerCase(Locale.ROOT)).filter(value -> value.getStatus() == AccountStatus.ACTIVE).orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "AUTHENTICATION_REQUIRED", "Vui lòng đăng nhập."));
        if (user.getAccountType() != AccountType.EMPLOYER) throw new ApiException(HttpStatus.FORBIDDEN, "ACCESS_DENIED", "Chỉ nhà tuyển dụng mới có quyền này.");
        return user;
    }
    private void validateSalary(JobPostingRequest request) { if (request.salaryMin() != null && request.salaryMax() != null && request.salaryMax() < request.salaryMin()) throw new ApiException(HttpStatus.BAD_REQUEST, "INVALID_SALARY", "Mức lương tối đa phải lớn hơn mức lương tối thiểu."); }
    private List<String> cleanSkills(List<String> skills) { return skills.stream().map(this::clean).filter(value -> value != null && !value.isBlank()).distinct().toList(); }
    private String clean(String value) { return value == null ? null : value.trim(); }
    private CompanyProfileResponse companyResponse(Company value) { return new CompanyProfileResponse(value.getId(), value.getName(), value.getLogoText(), value.getDescription(), value.getLocation(), value.getWebsite(), value.getCompanySize()); }
    private JobResponse.Detail detail(JobPosting job) { return new JobResponse.Detail(new JobResponse(job.getId(), job.getTitle(), new JobResponse.CompanySummary(job.getCompany().getId(), job.getCompany().getName(), job.getCompany().getLogoText()), job.getLocation(), job.getEmploymentType(), job.getSalaryMin(), job.getSalaryMax(), job.getExperienceYears(), List.copyOf(job.getSkills()), job.getCreatedAt(), job.getExpiresAt(), job.getCategory(), job.getLevel(), job.getWorkMode(), job.isCvRequired()), job.getDescription(), job.getRequirements(), job.getBenefits(), job.isPublished()); }
}
