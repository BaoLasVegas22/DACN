package com.jobconnect.auth.entity;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "app_users")
public class UserAccount {
    @Id @Column(length = 36, nullable = false, columnDefinition = "CHAR(36)")
    private String id;
    @Column(name = "full_name", length = 150, nullable = false)
    private String fullName;
    @Column(length = 254, nullable = false, unique = true)
    private String email;
    @Column(name = "password_hash", length = 255, nullable = false)
    private String passwordHash;
    @Enumerated(EnumType.STRING) @Column(name = "account_type", length = 16, nullable = false)
    private AccountType accountType;
    @Enumerated(EnumType.STRING) @Column(length = 32, nullable = false)
    private AccountStatus status;
    @Column(name = "created_at", nullable = false)
    private Instant createdAt;
    @Column(name = "email_verified_at")
    private Instant emailVerifiedAt;

    @Column(name="credential_version", nullable=false) private int credentialVersion;
    public int getCredentialVersion() { return credentialVersion; }

    protected UserAccount() {}

    public UserAccount(String fullName, String email, String passwordHash, AccountType accountType, Instant now) {
        this.id = UUID.randomUUID().toString();
        this.fullName = fullName;
        this.email = email;
        this.passwordHash = passwordHash;
        this.accountType = accountType;
        this.status = accountType == AccountType.EMPLOYER ? AccountStatus.PENDING_COMPANY_REVIEW : AccountStatus.PENDING_VERIFICATION;
        this.createdAt = now;
    }

    public void reviewCompanyRegistration(boolean approved) {
        if (status != AccountStatus.PENDING_COMPANY_REVIEW) throw new IllegalStateException("Registration already reviewed");
        status = approved ? AccountStatus.PENDING_VERIFICATION : AccountStatus.COMPANY_REJECTED;
    }

    public void verifyEmail(Instant now) {
        status = AccountStatus.ACTIVE;
        emailVerifiedAt = now;
    }

    public void activate(Instant now) {
        verifyEmail(now);
    }
    public void changePassword(String value) { passwordHash = value; }

    public String getId() { return id; }
    public String getFullName() { return fullName; }
    public String getEmail() { return email; }
    public String getPasswordHash() { return passwordHash; }
    public AccountType getAccountType() { return accountType; }
    public AccountStatus getStatus() { return status; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getEmailVerifiedAt() { return emailVerifiedAt; }
}
