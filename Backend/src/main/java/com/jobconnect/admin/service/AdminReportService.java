package com.jobconnect.admin.service;
import com.jobconnect.admin.dto.AdminReportResponse;
import com.jobconnect.applications.repository.ApplicationRepository;
import com.jobconnect.auth.entity.AccountType;
import com.jobconnect.auth.repository.UserAccountRepository;
import com.jobconnect.jobs.repository.CompanyRepository;
import com.jobconnect.jobs.repository.JobPostingRepository;
import org.springframework.stereotype.Service;
@Service
public class AdminReportService {
    private final UserAccountRepository users; private final CompanyRepository companies; private final JobPostingRepository jobs; private final ApplicationRepository applications;
    public AdminReportService(UserAccountRepository users, CompanyRepository companies, JobPostingRepository jobs, ApplicationRepository applications) { this.users = users; this.companies = companies; this.jobs = jobs; this.applications = applications; }
    public AdminReportResponse report() { var all = users.findAll(); return new AdminReportResponse(all.size(), all.stream().filter(u -> u.getAccountType() == AccountType.CANDIDATE).count(), all.stream().filter(u -> u.getAccountType() == AccountType.EMPLOYER).count(), companies.count(), jobs.count(), jobs.findAll().stream().filter(j -> j.isPublished()).count(), applications.count()); }
}
