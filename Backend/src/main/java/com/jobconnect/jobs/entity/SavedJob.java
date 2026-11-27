package com.jobconnect.jobs.entity;

import jakarta.persistence.*;

@Entity
@Table(name = "saved_jobs")
public class SavedJob {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id;
    @Column(name = "user_id", nullable = false, length = 36, columnDefinition = "CHAR(36)") private String userId;
    @Column(name = "job_id", nullable = false) private Long jobId;
    protected SavedJob() {}
}
