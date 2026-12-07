package com.jobconnect.jobs.dto;
import java.util.List;
import java.util.Map;
public record JobFiltersResponse(List<String> locations, List<String> skills, List<Map<String,Object>> categories,
 List<String> levels, List<String> workModes, List<String> employmentTypes) {}
