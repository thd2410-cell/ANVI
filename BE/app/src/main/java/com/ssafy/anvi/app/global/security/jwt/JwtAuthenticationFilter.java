package com.ssafy.anvi.app.global.security.jwt;

import com.ssafy.anvi.app.global.exception.BusinessException;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.util.StringUtils;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.List;

// @Component를 붙이지 않아 서블릿 필터에 자동 등록 방지, SecurityConfig 에서 명시적 등록
@RequiredArgsConstructor
public class JwtAuthenticationFilter extends OncePerRequestFilter {
    private static final String AUTHORIZATION_HEADER = "Authorization";
    private static final String BEARER_PREFIX = "Bearer ";

    private final JwtProvider jwtProvider;

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain) throws ServletException, IOException {
        String token = extractToken(request);

        if(token != null) {
            try {
                jwtProvider.validateToken(token);

                CustomUserPrincipal principal = new CustomUserPrincipal(
                        jwtProvider.getExamineeId(token),
                        jwtProvider.getExamId(token),
                        "EXAMINEE");

                // SecurityContext에 인증객체 저장
                UsernamePasswordAuthenticationToken authentication = new UsernamePasswordAuthenticationToken(principal, null, List.of());

                SecurityContextHolder.getContext().setAuthentication(authentication);
            } catch (BusinessException e) {
                // 유효하지 않은 토큰 => SecurityContext를 초기화 후 다음 필터로 pass
                SecurityContextHolder.clearContext();
            }
        }

        filterChain.doFilter(request, response);
    }


    /*************************************************************************
     * private helper method
     * ***********************************************************************/
    // Authorization 헤더에서 Bearer 토큰 추출
    private String extractToken(HttpServletRequest request) {
        String header = request.getHeader(AUTHORIZATION_HEADER);
        if(StringUtils.hasText(header) && header.startsWith(BEARER_PREFIX)) {
            return header.substring(BEARER_PREFIX.length());
        }
        return null;
    }
}
