package com.jobconnect.ai.dto;
import java.util.List;
public record CvScreeningResponse(Long applicationId, String candidateName, String jobTitle, int matchScore, List<String> matchedSkills, List<String> missingSkills, String recommendation) {}
