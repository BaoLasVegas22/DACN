package com.jobconnect.jobs.entity;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.List;
import org.hibernate.annotations.BatchSize;
import org.hibernate.annotations.Formula;

@Entity
@Table(name = "job_postings")
public class JobPosting {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "company_id", nullable = false) private Company company;
    @Column(nullable = false, length = 200) private String title;
    @Column(nullable = false, length = 100) private String location;
    @Column(name = "employment_type", nullable = false, length = 60) private String employmentType;
    @Column(name = "salary_min") private Long salaryMin;
    @Column(name = "salary_max") private Long salaryMax;
    @Formula("coalesce(salary_min, salary_max)") private Long salaryForSorting;
    @Column(name = "experience_years", nullable = false) private int experienceYears;
    @Column(nullable = false, columnDefinition = "TEXT") private String description;
    @Column(nullable = false, columnDefinition = "TEXT") private String requirements;
    @Column(nullable = false, columnDefinition = "TEXT") private String benefits;
    @Column(nullable = false) private boolean published;
    @Column(nullable = false) private boolean featured;
    @Column(name = "created_at", nullable = false) private Instant createdAt;
    @Column(name = "expires_at") private Instant expiresAt;
    @ElementCollection
    @CollectionTable(name = "job_skills", joinColumns = @JoinColumn(name = "job_id"))
    @OrderColumn(name = "skill_order")
    @Column(name = "skill", nullable = false, length = 80)
    @BatchSize(size = 50) private List<String> skills;

    @Column(name="category_code", nullable=false) private String category;
    @Column(name="job_level", nullable=false) private String level;
    @Column(name="work_mode", nullable=false) private String workMode;
    @Column(name="cv_required", nullable=false) private boolean cvRequired;
    public String getCategory() { return category; }
    public String getLevel() { return level; }
    public String getWorkMode() { return workMode; }
    public boolean isCvRequired() { return cvRequired; }
    protected JobPosting() {}
    public JobPosting(Company company, String title, String location, String employmentType, Long salaryMin,
            Long salaryMax, int experienceYears, String description, String requirements, String benefits,
            boolean published, Instant expiresAt, List<String> skills, Instant now) {
        this.company = company; this.title = title; this.location = location; this.employmentType = employmentType;
        this.salaryMin = salaryMin; this.salaryMax = salaryMax; this.experienceYears = experienceYears;
        this.description = description; this.requirements = requirements; this.benefits = benefits;
        this.published = published; this.featured = false; this.createdAt = now; this.expiresAt = expiresAt;
        this.skills = skills;
    }
    public void update(String title, String location, String employmentType, Long salaryMin, Long salaryMax,
            int experienceYears, String description, String requirements, String benefits, boolean published,
            Instant expiresAt, List<String> skills) {
        this.title = title; this.location = location; this.employmentType = employmentType;
        this.salaryMin = salaryMin; this.salaryMax = salaryMax; this.experienceYears = experienceYears;
        this.description = description; this.requirements = requirements; this.benefits = benefits;
        this.published = published; this.expiresAt = expiresAt; this.skills = skills;
    }
    public Long getId() { return id; }
    public Company getCompany() { return company; }
    public String getTitle() { return title; }
    public String getLocation() { return location; }
    public String getEmploymentType() { return employmentType; }
    public Long getSalaryMin() { return salaryMin; }
    public Long getSalaryMax() { return salaryMax; }
    public int getExperienceYears() { return experienceYears; }
    public String getDescription() { return description; }
    public String getRequirements() { return requirements; }
    public String getBenefits() { return benefits; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getExpiresAt() { return expiresAt; }
    public List<String> getSkills() { return skills; }
    public boolean isPublished() { return published; }
    public void setPublished(boolean value) { published = value; }
}
