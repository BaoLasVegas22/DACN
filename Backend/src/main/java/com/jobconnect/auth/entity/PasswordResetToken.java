package com.jobconnect.auth.entity;
import jakarta.persistence.*;
import java.time.Instant;
@Entity @Table(name = "password_reset_tokens")
public class PasswordResetToken {
    @Id @Column(name = "token_hash", length = 64, columnDefinition = "CHAR(64)") private String tokenHash;
    @ManyToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "user_id", nullable = false) private UserAccount user;
    @Column(name = "expires_at", nullable = false) private Instant expiresAt;
    @Column(name = "used_at") private Instant usedAt;
    protected PasswordResetToken() {}
    public PasswordResetToken(String tokenHash, UserAccount user, Instant expiresAt) { this.tokenHash = tokenHash; this.user = user; this.expiresAt = expiresAt; }
    public UserAccount getUser() { return user; }
    public Instant getExpiresAt() { return expiresAt; }
    public boolean isUsed() { return usedAt != null; }
    public void use(Instant now) { usedAt = now; }
}
