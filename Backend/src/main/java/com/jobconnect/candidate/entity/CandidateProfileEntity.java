package com.jobconnect.candidate.entity;

import com.jobconnect.auth.entity.UserAccount;
import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "candidate_profiles")
public class CandidateProfileEntity {
    @Id @Column(name = "user_id", length = 36, columnDefinition = "CHAR(36)") private String userId;
    @OneToOne(fetch = FetchType.LAZY, optional = false) @MapsId
    @JoinColumn(name = "user_id") private UserAccount user;
    @Column(name = "desired_title", length = 150) private String desiredTitle;
    @Column(length = 30) private String phone;
    @Column(length = 150) private String location;
    @Column(length = 2000) private String skills;
    @Column(length = 3000) private String bio;
    @Column(name = "updated_at", nullable = false) private Instant updatedAt;

    protected CandidateProfileEntity() {}
    public CandidateProfileEntity(UserAccount user, Instant now) { this.user = user; this.userId = user.getId(); this.updatedAt = now; }
    public void update(String desiredTitle, String phone, String location, String skills, String bio, Instant now) {
        this.desiredTitle = desiredTitle; this.phone = phone; this.location = location; this.skills = skills; this.bio = bio; this.updatedAt = now;
    }
    public String getUserId() { return userId; }
    public UserAccount getUser() { return user; }
    public String getDesiredTitle() { return desiredTitle; }
    public String getPhone() { return phone; }
    public String getLocation() { return location; }
    public String getSkills() { return skills; }
    public String getBio() { return bio; }
    public Instant getUpdatedAt() { return updatedAt; }
}
