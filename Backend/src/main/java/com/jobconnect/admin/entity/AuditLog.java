package com.jobconnect.admin.entity;
import jakarta.persistence.*;
import java.time.Instant;
@Entity @Table(name = "audit_logs")
public class AuditLog {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id;
    @Column(name = "actor_email", nullable = false, length = 254) private String actorEmail;
    @Column(name = "action_name", nullable = false, length = 100) private String action;
    @Column(name = "target_type", nullable = false, length = 80) private String targetType;
    @Column(name = "target_id", length = 80) private String targetId;
    @Column(length = 500) private String details;
    @Column(name = "created_at", nullable = false) private Instant createdAt;
    protected AuditLog() {}
    public AuditLog(String actorEmail, String action, String targetType, String targetId, String details, Instant createdAt) { this.actorEmail = actorEmail; this.action = action; this.targetType = targetType; this.targetId = targetId; this.details = details; this.createdAt = createdAt; }
    public Long getId() { return id; } public String getActorEmail() { return actorEmail; } public String getAction() { return action; } public String getTargetType() { return targetType; } public String getTargetId() { return targetId; } public String getDetails() { return details; } public Instant getCreatedAt() { return createdAt; }
}
