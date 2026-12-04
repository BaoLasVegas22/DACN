package com.jobconnect.admin.dto;
import jakarta.validation.constraints.*;
public record AdminSettingRequest(@NotBlank @Size(max = 500) String value) {}
