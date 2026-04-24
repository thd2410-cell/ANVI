package com.ssafy.anvi.web.domain.auth.service;

import com.ssafy.anvi.web.global.config.CookieProperties;
import com.ssafy.anvi.web.global.security.jwt.JwtProperties;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseCookie;
import org.springframework.stereotype.Service;

import java.time.Duration;

/**
 * Refresh Token HttpOnly 쿠키 입출력 전담 서비스.
 *
 * <p>쿠키 속성은 {@link CookieProperties}(name/path/sameSite/secure)와
 * {@link JwtProperties#refreshTokenExpiration()}(Max-Age)에서 파생된다.
 * 토큰 회전/발급/폐기 로직은 {@link AuthService} 담당이며,
 * 본 서비스는 HTTP 경계에서 cookie를 읽고 쓰는 책임만 갖는다.
 */
@Service
@RequiredArgsConstructor
public class RefreshCookieService {

    private final CookieProperties cookieProperties;
    private final JwtProperties jwtProperties;

    /**
     * Refresh Token을 HttpOnly cookie로 발급한다.
     * Max-Age는 {@link JwtProperties#refreshTokenExpiration()}(ms)에서 초 단위로 파생.
     */
    public void issue(HttpServletResponse response, String refreshToken) {
        CookieProperties.Refresh cfg = cookieProperties.refresh();
        long maxAgeSeconds = jwtProperties.refreshTokenExpiration() / 1000L;

        ResponseCookie cookie = ResponseCookie.from(cfg.name(), refreshToken)
                .httpOnly(true)
                .secure(cfg.secure())
                .path(cfg.path())
                .sameSite(cfg.sameSite())
                .maxAge(Duration.ofSeconds(maxAgeSeconds))
                .build();

        response.addHeader(HttpHeaders.SET_COOKIE, cookie.toString());
    }

    /**
     * 요청에서 refresh token cookie를 읽는다. 없으면 null.
     */
    public String read(HttpServletRequest request) {
        Cookie[] cookies = request.getCookies();
        if (cookies == null) {
            return null;
        }
        String name = cookieProperties.refresh().name();
        for (Cookie cookie : cookies) {
            if (name.equals(cookie.getName())) {
                String value = cookie.getValue();
                return (value == null || value.isBlank()) ? null : value;
            }
        }
        return null;
    }

    /**
     * Refresh Token cookie를 즉시 만료(Max-Age=0)시켜 클라이언트에서 폐기한다.
     * 동일한 name/path/sameSite/secure/HttpOnly 속성으로 재전송해야 브라우저가 일치 삭제한다.
     */
    public void clear(HttpServletResponse response) {
        CookieProperties.Refresh cfg = cookieProperties.refresh();

        ResponseCookie cookie = ResponseCookie.from(cfg.name(), "")
                .httpOnly(true)
                .secure(cfg.secure())
                .path(cfg.path())
                .sameSite(cfg.sameSite())
                .maxAge(Duration.ZERO)
                .build();

        response.addHeader(HttpHeaders.SET_COOKIE, cookie.toString());
    }
}
