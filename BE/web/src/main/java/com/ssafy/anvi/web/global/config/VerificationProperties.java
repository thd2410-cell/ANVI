package com.ssafy.anvi.web.global.config;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

@Validated
@ConfigurationProperties(prefix = "anvi.verification")
public record VerificationProperties(
        @Min(60)  @Max(3600) int codeTtlSeconds,
        @Min(10)  @Max(600)  int cooldownSeconds,
        @Min(4)   @Max(10)   int codeLength
) {
}
