package com.ssafy.anvi.web.domain.proctor.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.ssafy.anvi.web.domain.auth.service.RefreshCookieService;
import com.ssafy.anvi.web.domain.proctor.dto.ProctorResponseDto;
import com.ssafy.anvi.web.domain.proctor.service.ProctorService;
import com.ssafy.anvi.web.global.exception.BusinessException;
import com.ssafy.anvi.web.global.exception.ErrorCode;
import com.ssafy.anvi.web.global.exception.GlobalExceptionHandler;
import com.ssafy.anvi.web.global.response.GlobalResponseHandler;
import com.ssafy.anvi.web.global.security.principal.CustomUserPrincipal;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.context.annotation.TestConfiguration;
import org.springframework.http.MediaType;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.method.support.HandlerMethodArgumentResolver;
import org.springframework.web.method.support.ModelAndViewContainer;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;
import org.springframework.web.context.request.NativeWebRequest;
import org.springframework.core.MethodParameter;
import org.springframework.web.bind.support.WebDataBinderFactory;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(ProctorController.class)
@AutoConfigureMockMvc(addFilters = false)
@Import({
        GlobalExceptionHandler.class,
        GlobalResponseHandler.class,
        ProctorControllerTest.AuthenticationPrincipalResolverConfig.class
})
class ProctorControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private ProctorService proctorService;

    @MockBean
    private RefreshCookieService refreshCookieService;

    @Test
    @DisplayName("내 정보 조회 성공 시 200 응답과 프로필 데이터를 반환한다.")
    void getMe_Success() throws Exception {
        when(proctorService.getMe(1)).thenReturn(
                ProctorResponseDto.Profile.builder()
                        .proctorId(1)
                        .email("admin@anvi.io")
                        .name("홍길동")
                        .phone("01012345678")
                        .organization("SSAFY")
                        .admin(false)
                        .build()
        );

        mockMvc.perform(get("/api/v1/web/proctor/me"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.proctorId").value(1))
                .andExpect(jsonPath("$.data.email").value("admin@anvi.io"));
    }

    @Test
    @DisplayName("내 정보 수정 시 전화번호 검증에 실패하면 400 COMMON-002를 반환한다.")
    void updateMe_ValidationFail() throws Exception {
        mockMvc.perform(patch("/api/v1/web/proctor/me")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name": "홍길동",
                                  "phone": "01012",
                                  "organization": "SSAFY"
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.code").value("COMMON-002"));
    }

    @Test
    @DisplayName("비밀번호 변경 중 비즈니스 예외가 발생하면 PROCTOR-003으로 응답한다.")
    void changePassword_BusinessException() throws Exception {
        doThrow(new BusinessException(ErrorCode.PASSWORD_MISMATCH))
                .when(proctorService)
                .changePassword(eq(1), any());

        mockMvc.perform(patch("/api/v1/web/proctor/me/password")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "currentPassword": "Wrong1234!@",
                                  "newPassword": "NewPass1234!@"
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.code").value("PROCTOR-003"));
    }

    @Test
    @DisplayName("회원 탈퇴 성공 시 완료 메시지를 반환한다.")
    void withdraw_Success() throws Exception {
        mockMvc.perform(post("/api/v1/web/proctor/me/withdraw")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "code": "123456",
                                  "currentPassword": "Admin1234!@"
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.message").value("회원 탈퇴가 완료되었습니다."));
    }

    @TestConfiguration
    static class AuthenticationPrincipalResolverConfig implements WebMvcConfigurer {
        @Override
        public void addArgumentResolvers(java.util.List<HandlerMethodArgumentResolver> resolvers) {
            resolvers.add(new HandlerMethodArgumentResolver() {
                @Override
                public boolean supportsParameter(MethodParameter parameter) {
                    return parameter.hasParameterAnnotation(AuthenticationPrincipal.class)
                            && parameter.getParameterType().equals(CustomUserPrincipal.class);
                }

                @Override
                public Object resolveArgument(
                        MethodParameter parameter,
                        ModelAndViewContainer mavContainer,
                        NativeWebRequest webRequest,
                        WebDataBinderFactory binderFactory
                ) {
                    return new CustomUserPrincipal(1, "PROCTOR");
                }
            });
        }
    }
}
