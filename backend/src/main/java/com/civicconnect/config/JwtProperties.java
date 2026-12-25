package com.civicconnect.config;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

@Validated
@ConfigurationProperties(prefix = "app.jwt")
public record JwtProperties(
    @NotBlank(message = "JWT_SECRET must be set to a Base64-encoded 256-bit key")
    String secret,
    @Min(value = 60_000, message = "JWT expiration must be at least 60000 ms")
    long expirationMs
) {
}
