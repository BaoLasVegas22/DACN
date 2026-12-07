package com.jobconnect.recruitment.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.util.List;

public final class AiRequests {
 private AiRequests(){}
 public record Recommendations(@AssertTrue boolean consent,@Positive Long resumeId,@Size(max=200) String q,@Size(max=100) String location,@Size(max=40) String category){}
 public record Screening(@AssertTrue boolean consent,@Positive long jobId,@NotNull @Size(min=1,max=5) List<@Positive Long> applicationIds,
  @Size(max=20) List<@NotBlank @Size(max=80) String> skills,@Min(0) @Max(50) Integer experienceYears,@Min(10) @Max(90) Integer skillWeight){}
 public record Message(@NotNull @Pattern(regexp="user|assistant") String role,@NotBlank @Size(max=2000) String text){@Override public String toString(){return "Message[REDACTED]";}}
 public record Criteria(@Size(max=20) List<@NotBlank @Size(max=80) String> skills,@Min(0) @Max(50) Integer experienceYears,@Min(10) @Max(90) Integer skillWeight){}
 public record Chat(@AssertTrue boolean consent,@NotBlank @Size(max=1000) String message,@Positive Long jobId,@Size(max=5) List<@Positive Long> applicationIds,@Size(max=6) List<@Valid Message> history,@Positive Long resumeId,@Valid Criteria criteria){@Override public String toString(){return "Chat[REDACTED]";}}
 public record Settings(boolean enabled,@Min(10) @Max(90) int skillWeight,@Min(0) @Max(100) int displayThreshold){}
}
