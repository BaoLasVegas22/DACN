package com.jobconnect.applications.dto;

import com.jobconnect.applications.entity.ApplicationStatus;
import jakarta.validation.constraints.NotNull;

public record ApplicationStatusRequest(@NotNull(message = "Vui lòng chọn trạng thái.") ApplicationStatus status) {}
