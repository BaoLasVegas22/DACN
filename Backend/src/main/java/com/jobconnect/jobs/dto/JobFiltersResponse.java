package com.jobconnect.jobs.dto;

import java.util.List;

public record JobFiltersResponse(List<String> locations, List<String> skills) {}
