package com.jobconnect.auth.config;

import java.net.URI;
import java.time.Duration;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

@Validated
@ConfigurationProperties(prefix = "app")
public record AuthProperties(@NotNull URI frontendUrl, @NotBlank String mailFrom, @NotNull Duration verificationTtl,
        AdminProperties admin) {
    public record AdminProperties(boolean enabled, @NotBlank String email, @NotBlank String password,
            @NotBlank String fullName) {}
}
