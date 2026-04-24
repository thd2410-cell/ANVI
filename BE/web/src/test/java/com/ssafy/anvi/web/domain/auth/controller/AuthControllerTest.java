package com.ssafy.anvi.web.domain.auth.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.ssafy.anvi.web.domain.auth.dto.AuthResponseDto;
import com.ssafy.anvi.web.domain.auth.service.AuthService;
import com.ssafy.anvi.web.domain.auth.service.RefreshCookieService;
import com.ssafy.anvi.web.global.exception.BusinessException;
import com.ssafy.anvi.web.global.exception.ErrorCode;
import com.ssafy.anvi.web.global.exception.GlobalExceptionHandler;
import com.ssafy.anvi.web.global.response.GlobalResponseHandler;
import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentMatchers;
import org.mockito.Mockito;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(AuthController.class)
@AutoConfigureMockMvc(addFilters = false)
@Import({GlobalExceptionHandler.class, GlobalResponseHandler.class})
class AuthControllerTest {

    private static final String REFRESH_COOKIE = "ANVI_REFRESH";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockBean
    private AuthService authService;

    @MockBean
    private RefreshCookieService refreshCookieService;

    @Test
    @DisplayName("회원가입 성공 시 200 응답과 ApiResponse 래핑 데이터를 반환한다.")
    void signUp_Success() throws Exception {
        AuthResponseDto.SignUp response = AuthResponseDto.SignUp.builder()
                .proctorId(1)
                .email("admin@anvi.io")
                .name("홍길동")
                .build();

        when(authService.signUp(any())).thenReturn(response);

        mockMvc.perform(post("/api/v1/web/auth/signup")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new SignUpBody())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.code").value("SUCCESS"))
                .andExpect(jsonPath("$.data.proctorId").value(1))
                .andExpect(jsonPath("$.data.email").value("admin@anvi.io"));
    }

    @Test
    @DisplayName("로그인 요청 이메일 형식이 잘못되면 400 COMMON-002를 반환한다.")
    void login_InvalidEmailValidationFail() throws Exception {
        mockMvc.perform(post("/api/v1/web/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "email": "not-an-email",
                                  "password": "Admin1234!@"
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.code").value("COMMON-002"));
    }

    @Test
    @DisplayName("로그인 성공 시 응답 body에 access token을 반환하고 refresh cookie를 발급한다.")
    void login_Success_IssuesRefreshCookie() throws Exception {
        AuthResponseDto.Login body = AuthResponseDto.Login.builder()
                .accessToken("access-token")
                .proctorId(1)
                .name("홍길동")
                .admin(false)
                .build();

        when(authService.login(any())).thenReturn(new AuthService.LoginResult(body, "refresh-token"));

        mockMvc.perform(post("/api/v1/web/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "email": "admin@anvi.io",
                                  "password": "Admin1234!@"
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.accessToken").value("access-token"))
                // cookie 발급은 RefreshCookieService에 위임되었는지만 검증 — 실제 Set-Cookie 헤더는 stub에서 기록되지 않음
                .andExpect(jsonPath("$.data.refreshToken").doesNotExist());

        Mockito.verify(refreshCookieService).issue(any(), ArgumentMatchers.eq("refresh-token"));
    }

    @Test
    @DisplayName("토큰 재발급 요청은 cookie에서 refresh token을 읽어 서비스에 위임한다.")
    void refresh_Success_ReadsCookie() throws Exception {
        AuthResponseDto.Token body = AuthResponseDto.Token.builder()
                .accessToken("new-access")
                .build();
        when(refreshCookieService.read(any())).thenReturn("valid-refresh");
        when(authService.refresh("valid-refresh"))
                .thenReturn(new AuthService.RefreshResult(body, "new-refresh"));

        mockMvc.perform(post("/api/v1/web/auth/refresh")
                        .cookie(new Cookie(REFRESH_COOKIE, "valid-refresh")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.accessToken").value("new-access"));

        Mockito.verify(refreshCookieService).issue(any(), ArgumentMatchers.eq("new-refresh"));
        Mockito.verify(refreshCookieService, Mockito.never()).clear(any());
    }

    @Test
    @DisplayName("토큰 재발급 중 서비스 예외가 발생하면 해당 에러코드를 반환하고 쿠키를 폐기한다.")
    void refresh_BusinessException_ClearsCookie() throws Exception {
        when(refreshCookieService.read(any())).thenReturn("invalid-token");
        when(authService.refresh("invalid-token"))
                .thenThrow(new BusinessException(ErrorCode.INVALID_REFRESH_TOKEN));

        mockMvc.perform(post("/api/v1/web/auth/refresh")
                        .cookie(new Cookie(REFRESH_COOKIE, "invalid-token")))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.code").value("AUTH-005"));

        Mockito.verify(refreshCookieService).clear(any());
    }

    @Test
    @DisplayName("쿠키 없이 /refresh 호출 시 AUTH-005를 반환하고 쿠키 폐기를 시도한다.")
    void refresh_NoCookie_ReturnsAuth005() throws Exception {
        when(refreshCookieService.read(any())).thenReturn(null);
        when(authService.refresh(null))
                .thenThrow(new BusinessException(ErrorCode.INVALID_REFRESH_TOKEN));

        mockMvc.perform(post("/api/v1/web/auth/refresh"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("AUTH-005"));

        Mockito.verify(refreshCookieService).clear(any());
    }

    @Test
    @DisplayName("로그아웃은 성공 여부와 무관하게 refresh cookie를 폐기한다.")
    void logout_AlwaysClearsCookie() throws Exception {
        when(refreshCookieService.read(any())).thenReturn("valid-refresh");
        // 서비스는 void — 성공 경로

        mockMvc.perform(post("/api/v1/web/auth/logout")
                        .cookie(new Cookie(REFRESH_COOKIE, "valid-refresh")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.message").value("로그아웃되었습니다."));

        Mockito.verify(refreshCookieService).clear(any());
    }

    @Test
    @DisplayName("로그아웃 실패(만료 refresh) 경우에도 쿠키는 폐기된다.")
    void logout_OnFailure_StillClearsCookie() throws Exception {
        when(refreshCookieService.read(any())).thenReturn("expired");
        Mockito.doThrow(new BusinessException(ErrorCode.TOKEN_EXPIRED))
                .when(authService).logout("expired");

        mockMvc.perform(post("/api/v1/web/auth/logout")
                        .cookie(new Cookie(REFRESH_COOKIE, "expired")))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("AUTH-004"));

        Mockito.verify(refreshCookieService).clear(any());
    }

    private static class SignUpBody {
        public String email = "admin@anvi.io";
        public String password = "Admin1234!@";
        public String name = "홍길동";
        public String phone = "01012345678";
        public String organization = "SSAFY";
    }
}
