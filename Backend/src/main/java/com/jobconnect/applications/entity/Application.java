package com.jobconnect.applications.entity;

import com.jobconnect.auth.entity.UserAccount;
import com.jobconnect.jobs.entity.JobPosting;
import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "applications", uniqueConstraints = @UniqueConstraint(name = "uk_application_candidate_job", columnNames = {"candidate_id", "job_id"}))
public class Application {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "candidate_id", nullable = false) private UserAccount candidate;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "job_id", nullable = false) private JobPosting job;
    @Enumerated(EnumType.STRING) @Column(nullable = false, length = 24) private ApplicationStatus status;
    @Column(name = "cover_letter", columnDefinition = "TEXT") private String coverLetter;
    @Column(name = "resume_url", length = 500) private String resumeUrl;
    @Column(name = "created_at", nullable = false) private Instant createdAt;
    @Column(name = "updated_at", nullable = false) private Instant updatedAt;

    protected Application() {}

    public Application(UserAccount candidate, JobPosting job, String coverLetter, String resumeUrl, Instant now) {
        this.candidate = candidate;
        this.job = job;
        this.coverLetter = coverLetter;
        this.resumeUrl = resumeUrl;
        this.status = ApplicationStatus.SUBMITTED;
        this.createdAt = now;
        this.updatedAt = now;
    }

    public void changeStatus(ApplicationStatus next, Instant now) {
        if (status == ApplicationStatus.WITHDRAWN || status == ApplicationStatus.ACCEPTED || status == ApplicationStatus.REJECTED) return;
        status = next;
        updatedAt = now;
    }

    public void withdraw(Instant now) {
        if (status == ApplicationStatus.ACCEPTED || status == ApplicationStatus.REJECTED) return;
        status = ApplicationStatus.WITHDRAWN;
        updatedAt = now;
    }

    public Long getId() { return id; }
    public UserAccount getCandidate() { return candidate; }
    public JobPosting getJob() { return job; }
    public ApplicationStatus getStatus() { return status; }
    public String getCoverLetter() { return coverLetter; }
    public String getResumeUrl() { return resumeUrl; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
}
