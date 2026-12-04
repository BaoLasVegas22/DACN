package com.jobconnect.candidate.entity;

import com.jobconnect.auth.entity.UserAccount;
import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "candidate_cvs")
public class CandidateCvEntity {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id;
    @ManyToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "user_id", nullable = false) private UserAccount user;
    @Column(name = "file_name", nullable = false, length = 255) private String fileName;
    @Column(name = "file_url", length = 500) private String fileUrl;
    @Column(name = "storage_key", length = 120) private String storageKey;
    @Column(name = "is_default", nullable = false) private boolean defaultCv;
    @Column(name = "created_at", nullable = false) private Instant createdAt;

    protected CandidateCvEntity() {}
    public CandidateCvEntity(UserAccount user, String fileName, String fileUrl, Instant now) { this.user = user; this.fileName = fileName; this.fileUrl = fileUrl; this.createdAt = now; }
    public void setDefaultCv(boolean value) { defaultCv = value; }
    public void setFileUrl(String value) { fileUrl = value; }
    public void setStorageKey(String value) { storageKey = value; }
    public Long getId() { return id; }
    public UserAccount getUser() { return user; }
    public String getFileName() { return fileName; }
    public String getFileUrl() { return fileUrl; }
    public String getStorageKey() { return storageKey; }
    public boolean isDefaultCv() { return defaultCv; }
    public Instant getCreatedAt() { return createdAt; }
}
