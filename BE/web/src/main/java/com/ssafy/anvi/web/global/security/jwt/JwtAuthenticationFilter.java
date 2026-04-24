package com.ssafy.anvi.web.global.security.jwt;

import com.ssafy.anvi.web.domain.auth.service.TokenVersionService;
import com.ssafy.anvi.web.global.exception.ErrorCode;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpHeaders;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

/**
 * 모든 요청에서 Authorization 헤더의 access token을 검증하고 SecurityContext를 채운다.
 *
 * <p>오류 분기:
 * <ul>
 *   <li>토큰 없음 → SecurityContext 비움 (anonymous; permitAll 경로면 통과, 그 외는 EntryPoint가 AUTH-001)</li>
 *   <li>형식/서명 오류({@link TokenStatus#INVALID}) → AUTH-011</li>
 *   <li>만료({@link TokenStatus#EXPIRED}) → AUTH-004</li>
 *   <li>refresh 토큰을 Bearer에 사용 → AUTH-012</li>
 *   <li>token version 불일치 → AUTH-010</li>
 * </ul>
 *
 * <p>실제 응답은 {@code CustomAuthenticationEntryPoint}가 attribute를 읽어 처리한다.
 */
@Slf4j
@RequiredArgsConstructor
public class JwtAuthenticationFilter extends OncePerRequestFilter {
    private static final String BEARER_PREFIX = "Bearer ";

    /** EntryPoint가 읽는 ErrorCode 전달용 attribute key. */
    public static final String AUTH_ERROR_ATTRIBUTE = "anvi.auth.error";

    private final JwtProvider jwtProvider;
    private final TokenVersionService tokenVersionService;

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain) throws ServletException, IOException {
        String token = resolveToken(request);

        if (token == null) {
            filterChain.doFilter(request, response);
            return;
        }

        JwtProvider.ParsedToken parsed = jwtProvider.parseClaims(token);
        TokenStatus status = parsed.status();
        switch (status) {
            case EXPIRED -> {
                request.setAttribute(AUTH_ERROR_ATTRIBUTE, ErrorCode.TOKEN_EXPIRED);
                filterChain.doFilter(request, response);
                return;
            }
            case INVALID -> {
                request.setAttribute(AUTH_ERROR_ATTRIBUTE, ErrorCode.INVALID_TOKEN);
                filterChain.doFilter(request, response);
                return;
            }
            case VALID -> {
                // fall through
            }
        }

        var claims = parsed.claims();

        // refresh 토큰이 Bearer로 들어오면 명확히 거절 (access 전용 경로)
        if (!JwtProvider.TYPE_ACCESS.equals(jwtProvider.getTokenType(claims))) {
            request.setAttribute(AUTH_ERROR_ATTRIBUTE, ErrorCode.INVALID_TOKEN_TYPE);
            filterChain.doFilter(request, response);
            return;
        }

        Integer userId = jwtProvider.getUserId(claims);
        long tokenVer = jwtProvider.getVersion(claims);
        long currentVer = tokenVersionService.get(userId);

        if (tokenVer != currentVer) {
            // 비밀번호 변경/리셋, 로그아웃, 회원 탈퇴 등으로 무효화된 토큰.
            request.setAttribute(AUTH_ERROR_ATTRIBUTE, ErrorCode.TOKEN_REVOKED);
            filterChain.doFilter(request, response);
            return;
        }

        Authentication authentication = jwtProvider.getAuthentication(claims);
        SecurityContextHolder.getContext().setAuthentication(authentication);
        filterChain.doFilter(request, response);
    }

    private String resolveToken(HttpServletRequest request) {
        String bearerToken = request.getHeader(HttpHeaders.AUTHORIZATION);

        if (bearerToken == null || !bearerToken.startsWith(BEARER_PREFIX)) {
            return null;
        }

        return bearerToken.substring(BEARER_PREFIX.length());
    }
}
