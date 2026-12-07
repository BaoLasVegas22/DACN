package com.jobconnect.ai.dto;
import java.util.List;
public record JobRecommendationResponse(Long jobId, String title, String companyName, String location, int matchScore, List<String> matchedSkills) {}
