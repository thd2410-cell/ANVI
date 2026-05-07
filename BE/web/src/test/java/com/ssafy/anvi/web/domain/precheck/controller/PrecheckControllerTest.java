package com.ssafy.anvi.web.domain.precheck.controller;

import com.ssafy.anvi.web.domain.precheck.dto.PrecheckResponseDto;
import com.ssafy.anvi.web.domain.precheck.service.PrecheckService;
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
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.core.MethodParameter;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.bind.support.WebDataBinderFactory;
import org.springframework.web.context.request.NativeWebRequest;
import org.springframework.web.method.support.HandlerMethodArgumentResolver;
import org.springframework.web.method.support.ModelAndViewContainer;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import java.util.List;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * PrecheckController 의 GET /api/v1/web/examinee/{examineeId}/precheck 동작 검증.
 * - 200 응답에서 응답 JSON 의 모든 필드 노출 확인 (allPassed = true / false 두 케이스).
 * - 404 응답 분기: EXAMINEE-001 / DEVICE-002 / PRECHECK-001 모두 검증.
 */
@WebMvcTest(PrecheckController.class)
@AutoConfigureMockMvc(addFilters = false)
@Import({
        GlobalExceptionHandler.class,
        GlobalResponseHandler.class,
        PrecheckControllerTest.AuthenticationPrincipalResolverConfig.class
})
class PrecheckControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private PrecheckService precheckService;

    private static final Integer PROCTOR_ID = 1;
    private static final Integer EXAMINEE_ID = 100;
    private static final Integer DEVICE_ID = 500;

    // ============================================================ 200

    @Test
    @DisplayName("사전 점검 결과 조회 성공 시 200 + 모든 항목 통과 케이스 (allPassed=true) JSON 단언.")
    void getByExaminee_Success_AllPassed() throws Exception {
        PrecheckResponseDto.Result result = PrecheckResponseDto.Result.builder()
                .deviceId(DEVICE_ID)
                .identityVerified(true)
                .environmentVerified(true)
                .cameraPositionVerified(true)
                .batteryOptimizationOff(true)
                .allPassed(true)
                .deviceStatus("{\"battery\": 87}")
                .build();
        when(precheckService.getByExaminee(PROCTOR_ID, EXAMINEE_ID)).thenReturn(result);

        mockMvc.perform(get("/api/v1/web/examinee/100/precheck"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.deviceId").value(DEVICE_ID))
                .andExpect(jsonPath("$.data.identityVerified").value(true))
                .andExpect(jsonPath("$.data.environmentVerified").value(true))
                .andExpect(jsonPath("$.data.cameraPositionVerified").value(true))
                .andExpect(jsonPath("$.data.batteryOptimizationOff").value(true))
                .andExpect(jsonPath("$.data.allPassed").value(true))
                .andExpect(jsonPath("$.data.deviceStatus").value("{\"battery\": 87}"));
    }

    @Test
    @DisplayName("사전 점검 결과 조회 성공 시 일부 항목 실패 (allPassed=false) JSON 단언.")
    void getByExaminee_Success_PartialFail() throws Exception {
        PrecheckResponseDto.Result result = PrecheckResponseDto.Result.builder()
                .deviceId(DEVICE_ID)
                .identityVerified(true)
                .environmentVerified(false)
                .cameraPositionVerified(true)
                .batteryOptimizationOff(true)
                .allPassed(false)
                .deviceStatus(null)
                .build();
        when(precheckService.getByExaminee(PROCTOR_ID, EXAMINEE_ID)).thenReturn(result);

        mockMvc.perform(get("/api/v1/web/examinee/100/precheck"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.environmentVerified").value(false))
                .andExpect(jsonPath("$.data.allPassed").value(false));
    }

    // ============================================================ 404

    @Test
    @DisplayName("응시자 미존재 시 404 EXAMINEE-001 반환.")
    void getByExaminee_ExamineeNotFound_Returns404() throws Exception {
        when(precheckService.getByExaminee(PROCTOR_ID, EXAMINEE_ID))
                .thenThrow(new BusinessException(ErrorCode.EXAMINEE_NOT_FOUND));

        mockMvc.perform(get("/api/v1/web/examinee/100/precheck"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("EXAMINEE-001"));
    }

    @Test
    @DisplayName("기기 등록 0건 시 404 DEVICE-002 반환.")
    void getByExaminee_DeviceNotRegistered_Returns404() throws Exception {
        when(precheckService.getByExaminee(PROCTOR_ID, EXAMINEE_ID))
                .thenThrow(new BusinessException(ErrorCode.DEVICE_NOT_REGISTERED));

        mockMvc.perform(get("/api/v1/web/examinee/100/precheck"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("DEVICE-002"));
    }

    @Test
    @DisplayName("기기는 있으나 사전 점검 미수행 시 404 PRECHECK-001 반환.")
    void getByExaminee_PrecheckNotPerformed_Returns404() throws Exception {
        when(precheckService.getByExaminee(PROCTOR_ID, EXAMINEE_ID))
                .thenThrow(new BusinessException(ErrorCode.PRECHECK_NOT_PERFORMED));

        mockMvc.perform(get("/api/v1/web/examinee/100/precheck"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("PRECHECK-001"));
    }

    // ============================================================ AuthenticationPrincipal 주입 헬퍼
    @TestConfiguration
    static class AuthenticationPrincipalResolverConfig implements WebMvcConfigurer {
        @Override
        public void addArgumentResolvers(List<HandlerMethodArgumentResolver> resolvers) {
            resolvers.add(new HandlerMethodArgumentResolver() {
                @Override
                public boolean supportsParameter(MethodParameter parameter) {
                    return parameter.hasParameterAnnotation(AuthenticationPrincipal.class)
                            && parameter.getParameterType().equals(CustomUserPrincipal.class);
                }

                @Override
                public Object resolveArgument(MethodParameter parameter,
                                              ModelAndViewContainer mavContainer,
                                              NativeWebRequest webRequest,
                                              WebDataBinderFactory binderFactory) {
                    return new CustomUserPrincipal(PROCTOR_ID, "PROCTOR");
                }
            });
        }
    }
}
