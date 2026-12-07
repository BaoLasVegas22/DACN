package com.jobconnect.applications.dto;

import jakarta.validation.constraints.Size;

public record ApplicationRequest(
        @Size(max = 5000, message = "Thư giới thiệu không được vượt quá 5000 ký tự.") String coverLetter,
        @Size(max = 500, message = "Đường dẫn CV không được vượt quá 500 ký tự.") String resumeUrl) {
}
