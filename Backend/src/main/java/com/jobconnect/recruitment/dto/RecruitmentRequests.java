package com.jobconnect.recruitment.dto;

import jakarta.validation.constraints.*;
import java.time.Instant;
import java.util.List;

public final class RecruitmentRequests {
 private RecruitmentRequests() {}
 private static final Instant DATE_LIMIT=Instant.parse("+10000-01-01T00:00:00Z");
 public record Profile(@NotBlank @Size(max=150) String fullName, @Size(max=120) String title,
  @Size(max=30) String phone, @Size(max=160) String location, @Size(max=2000) String summary,
  @Size(max=2000) String skills, boolean searchable, boolean jobAlerts,
  @Size(max=40) String alertCategory, @Size(max=100) String alertLocation, @Size(max=200) String alertKeyword) {}
 public record Resume(@NotBlank @Size(max=150) String label, @Pattern(regexp="modern|professional|minimal") @NotNull String template,
  @NotBlank @Size(max=100) String name, @NotBlank @Size(max=120) String title,
  @Email @NotBlank @Size(max=254) String email, @Size(max=30) String phone, @Size(max=160) String location,
  @Size(max=2000) String summary, @Size(max=2000) String experience, @Size(max=2000) String education,
  @Size(max=2000) String skills, boolean isDefault) {}
 public record Company(@NotBlank @Size(max=150) String name, @NotBlank @Size(max=20) String logoText,
  @NotBlank @Size(max=100) String industry, @NotBlank @Size(max=80) String size,
  @NotBlank @Size(max=300) String address, @Size(max=300) String website, @NotBlank @Size(max=5000) String introduction) {}
 public record Posting(@NotBlank @Size(max=200) String title, @NotBlank @Size(max=100) String location,
  @Pattern(regexp="Toàn thời gian|Bán thời gian|Thực tập|Thời vụ|Hợp đồng") @NotNull String employmentType,
  @Min(0) @Max(10000000000L) Long salaryMin, @Min(0) @Max(10000000000L) Long salaryMax,
  @Min(0) @Max(50) int experienceYears, @NotBlank @Size(max=40) String category,
  @Pattern(regexp="entry|staff|senior|manager|director") @NotNull String level,
  @Pattern(regexp="onsite|hybrid|remote") @NotNull String workMode, boolean cvRequired,
  @Size(max=20) @NotNull List<@NotBlank @Size(max=80) String> skills,
  @NotBlank @Size(max=15000) String description, @NotBlank @Size(max=15000) String requirements,
  @NotBlank @Size(max=15000) String benefits, @NotNull @Future Instant expiresAt) {
  @AssertTrue(message="Ngày giờ không được vượt quá năm 9999.") public boolean isSupportedDate(){return expiresAt==null||expiresAt.isBefore(DATE_LIMIT);}
 }
 public record Apply(@Positive long jobId, @Positive Long resumeId, @NotBlank @Size(max=150) String fullName,
  @NotBlank @Size(max=30) String phone, @Size(max=2000) String message, Boolean aiConsent) {
  public Apply { aiConsent=Boolean.TRUE.equals(aiConsent); }
 }
 public record Status(@NotBlank @Size(max=30) String status) {}
 public record Interview(@NotNull @Future Instant startsAt, @NotBlank @Size(max=300) String location, @Size(max=1000) String note) {
  @AssertTrue(message="Ngày giờ không được vượt quá năm 9999.") public boolean isSupportedDate(){return startsAt==null||startsAt.isBefore(DATE_LIMIT);}
 }
 public record Report(@Positive long jobId, @NotBlank @Size(max=2000) String reason) {}
 public record Review(boolean approved, @Size(max=1000) String note) {}
 public record Enabled(boolean enabled) {}
}
