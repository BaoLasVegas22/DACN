package com.jobconnect.interviews.entity;

import com.jobconnect.applications.entity.Application;
import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "interviews")
public class Interview {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id;
    @ManyToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "application_id", nullable = false) private Application application;
    @Column(name = "scheduled_at", nullable = false) private Instant scheduledAt;
    @Column(nullable = false, length = 40) private String mode;
    @Column(length = 255) private String location;
    @Column(length = 2000) private String note;
    @Enumerated(EnumType.STRING) @Column(nullable = false, length = 20) private InterviewStatus status;
    @Column(name = "created_at", nullable = false) private Instant createdAt;
    @Column(name = "updated_at", nullable = false) private Instant updatedAt;

    protected Interview() {}
    public Interview(Application application, Instant scheduledAt, String mode, String location, String note, Instant now) {
        this.application = application; this.scheduledAt = scheduledAt; this.mode = mode; this.location = location; this.note = note;
        this.status = InterviewStatus.INVITED; this.createdAt = now; this.updatedAt = now;
    }
    public void changeStatus(InterviewStatus next, Instant now) { if (status != InterviewStatus.CANCELLED) { status = next; updatedAt = now; } }
    public Long getId() { return id; }
    public Application getApplication() { return application; }
    public Instant getScheduledAt() { return scheduledAt; }
    public String getMode() { return mode; }
    public String getLocation() { return location; }
    public String getNote() { return note; }
    public InterviewStatus getStatus() { return status; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
}
