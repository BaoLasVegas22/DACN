package com.jobconnect.interviews.dto;

import com.jobconnect.interviews.entity.InterviewStatus;
import jakarta.validation.constraints.NotNull;

public record InterviewStatusRequest(@NotNull InterviewStatus status) {}
