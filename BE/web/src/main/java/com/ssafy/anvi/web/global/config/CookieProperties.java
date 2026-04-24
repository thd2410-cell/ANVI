package com.ssafy.anvi.web.global.config;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

/**
 * HttpOnly refresh token 쿠키 전달 설정.
 *
 * <p>application yaml 매핑 prefix: {@code anvi.cookie}
 *
 * <pre>
 * anvi:
 *   cookie:
 *     refresh:
 *       name: ANVI_REFRESH
 *       path: /api/v1/web/auth
 *       same-site: Strict
 *       secure: false     # local (HTTP) / prod=true (HTTPS only)
 * </pre>
 *
 * <p>Max-Age는 {@link JwtProperties#refreshTokenExpiration()} 에서 파생되므로 여기서는 관리하지 않는다.
 * {@code Domain}은 의도적으로 비워 둔다 (브라우저 기본 = host-only, subdomain으로 새지 않음).
 */
@Validated
@ConfigurationProperties(prefix = "anvi.cookie")
public record CookieProperties(
        @Valid @NotNull Refresh refresh
) {
    public record Refresh(
            @NotBlank String name,
            @NotBlank String path,
            /** "Strict" | "Lax" | "None" */
            @NotBlank String sameSite,
            boolean secure
    ) {}
}
