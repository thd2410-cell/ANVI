package com.ssafy.anvi.app.global.security.jwt;

import com.ssafy.anvi.app.global.exception.BusinessException;
import com.ssafy.anvi.app.global.exception.ErrorCode;
import org.assertj.core.api.Assertions;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentMatchers;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Mockito;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetails;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.willThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

@ExtendWith(MockitoExtension.class)
public class JwtAuthenticationFilterTest {
    @Mock private JwtProvider jwtProvider;
    @InjectMocks private JwtAuthenticationFilter jwtAuthenticationFilter;

    @AfterEach // 테스트 오염 방지를 위해 테스트가 끝날때 마다 SecurityContext 초기화
    void tearDown() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void 유효한_Bearer토큰_요청_principal_생성_테스트() throws Exception {
        // given
        String validToken = "valid.jwt.token";
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.addHeader("Authorization", "Bearer " + validToken);

        given(jwtProvider.getExamineeId(validToken)).willReturn(1);
        given(jwtProvider.getExamId(validToken)).willReturn(2);

        // when
        jwtAuthenticationFilter.doFilterInternal(request, new MockHttpServletResponse(), new MockFilterChain());

        // then
        Object principal = SecurityContextHolder.getContext().getAuthentication().getPrincipal();
        assertThat(principal).isInstanceOf(CustomUserPrincipal.class);

        CustomUserPrincipal userPrincipal = (CustomUserPrincipal) principal;
        assertThat(userPrincipal.getExamineeId()).isEqualTo(1);
        assertThat(userPrincipal.getExamId()).isEqualTo(2);
    }

    @Test
    void 유효하지_않은_토큰_요청_principal_생성X_테스트() throws Exception {
        // given
        String invalidToken = "invalid.jwt.token";
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.addHeader("Authorization", "Bearer " + invalidToken);

        willThrow(new BusinessException(ErrorCode.EXAMINEE_TOKEN_INVALID))
                .given(jwtProvider).validateToken(invalidToken);

        // when
        jwtAuthenticationFilter.doFilterInternal(request, new MockHttpServletResponse(), new MockFilterChain());

        // then
        assertThat(SecurityContextHolder.getContext().getAuthentication()).isNull();
    }


    @Test
    void 헤더가_없는_요청_필터_통과_테스트() throws Exception {
        // given
        MockHttpServletRequest request = new MockHttpServletRequest();
        MockFilterChain filterChain = new MockFilterChain();

        // when
        jwtAuthenticationFilter.doFilterInternal(request, new MockHttpServletResponse(), filterChain);

        // then
        verify(jwtProvider, never()).validateToken(ArgumentMatchers.any());
        assertThat(SecurityContextHolder.getContext().getAuthentication()).isNull();
    }
}
