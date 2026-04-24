package com.ssafy.anvi.web.global.config;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

/**
 * 민감 엔드포인트(로그인, 비밀번호 코드 발송, 비밀번호 리셋)의 sliding window rate limit 설정.
 *
 * application yaml 매핑 prefix: anvi.rate-limit
 *
 * anvi:
 *   rate-limit:
 *     login:           { max-attempts: 10, window-seconds: 60 }
 *     password-send:   { max-attempts: 3,  window-seconds: 60 }
 *     password-reset:  { max-attempts: 5,  window-seconds: 60 }
 */
@Validated
@ConfigurationProperties(prefix = "anvi.rate-limit")
public record RateLimitProperties(
        @NotNull @Valid Bucket login,
        @NotNull @Valid Bucket passwordSend,
        @NotNull @Valid Bucket passwordReset
) {
    public record Bucket(
            @Min(1) int maxAttempts,
            @Min(1) int windowSeconds
    ) {}
}
