package com.civicconnect.config;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

@Validated
@ConfigurationProperties(prefix = "app.storage")
public record StorageProperties(
    @NotBlank String uploadDir,
    @Min(1) int maxFilesPerComplaint,
    @Min(1024) long maxFileSizeBytes
) {
}
