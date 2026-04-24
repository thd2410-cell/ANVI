package com.ssafy.anvi.web.global.security.jwt;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

@Validated
@ConfigurationProperties(prefix = "jwt")
public record JwtProperties(
        @NotBlank
        @Size(min = 32, message = "JWT secret은 HMAC-SHA-256 최소 길이(32바이트) 이상이어야 합니다.")
        String secret,

        @Min(value = 60_000, message = "access token 만료는 최소 1분 이상이어야 합니다.")
        long accessTokenExpiration,

        @Min(value = 60_000, message = "refresh token 만료는 최소 1분 이상이어야 합니다.")
        long refreshTokenExpiration
) {
}
