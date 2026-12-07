package com.jobconnect.interviews.dto;

import jakarta.validation.constraints.*;
import java.time.Instant;

public record InterviewRequest(@NotNull(message = "Vui lòng chọn thời gian.") Instant scheduledAt,
        @NotBlank @Size(max = 40) String mode, @Size(max = 255) String location, @Size(max = 2000) String note) {}
