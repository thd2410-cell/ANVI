package com.ssafy.anvi.web.domain.device.controller;

import com.ssafy.anvi.web.domain.device.dto.DeviceResponseDto;
import com.ssafy.anvi.web.domain.device.service.DeviceService;
import com.ssafy.anvi.web.domain.device.type.AiDelegate;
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

import java.time.LocalDateTime;
import java.util.List;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(DeviceController.class)
@AutoConfigureMockMvc(addFilters = false)
@Import({
        GlobalExceptionHandler.class,
        GlobalResponseHandler.class,
        DeviceControllerTest.AuthenticationPrincipalResolverConfig.class
})
class DeviceControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private DeviceService deviceService;

    private static final Integer PROCTOR_ID = 1;
    private static final Integer EXAMINEE_ID = 100;
    private static final Integer DEVICE_ID = 500;

    // ============================================================ 9.1 GET /examinee/{id}/device

    @Test
    @DisplayName("기기 정보 조회 성공 시 200 응답과 device 필드들을 반환한다.")
    void getByExaminee_Success() throws Exception {
        DeviceResponseDto.Info info = DeviceResponseDto.Info.builder()
                .deviceId(DEVICE_ID)
                .deviceModel("Galaxy S24")
                .osVersion("Android 14")
                .appVersion("1.2.3")
                .aiDelegate(AiDelegate.NPU)
                .deviceInfo("{\"battery\":85}")
                .currentStatus("CONNECTED")
                .lastHeartbeat(LocalDateTime.of(2026, 5, 1, 10, 0))
                .createdAt(LocalDateTime.of(2026, 5, 1, 9, 0))
                .build();
        when(deviceService.getByExaminee(PROCTOR_ID, EXAMINEE_ID)).thenReturn(info);

        mockMvc.perform(get("/api/v1/web/examinee/100/device"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.deviceId").value(DEVICE_ID))
                .andExpect(jsonPath("$.data.deviceModel").value("Galaxy S24"))
                .andExpect(jsonPath("$.data.aiDelegate").value("NPU"))
                .andExpect(jsonPath("$.data.currentStatus").value("CONNECTED"))
                .andExpect(jsonPath("$.data.deviceInfo").value("{\"battery\":85}"));
    }

    @Test
    @DisplayName("기기 정보 조회 시 응시자 미존재 → 404 EXAMINEE-001.")
    void getByExaminee_ExamineeNotFound_Returns404() throws Exception {
        when(deviceService.getByExaminee(PROCTOR_ID, EXAMINEE_ID))
                .thenThrow(new BusinessException(ErrorCode.EXAMINEE_NOT_FOUND));

        mockMvc.perform(get("/api/v1/web/examinee/100/device"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("EXAMINEE-001"));
    }

    @Test
    @DisplayName("기기 정보 조회 시 device 0건 → 404 DEVICE-002.")
    void getByExaminee_DeviceNotRegistered_Returns404() throws Exception {
        when(deviceService.getByExaminee(PROCTOR_ID, EXAMINEE_ID))
                .thenThrow(new BusinessException(ErrorCode.DEVICE_NOT_REGISTERED));

        mockMvc.perform(get("/api/v1/web/examinee/100/device"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("DEVICE-002"));
    }

    // ============================================================ 9.2 GET /device/{id}/status/history

    @Test
    @DisplayName("기기 상태 이력 조회 성공 시 200 응답과 raw code (DEV_*) 그대로 반환.")
    void statusHistory_Success() throws Exception {
        DeviceResponseDto.StatusHistoryItem item = DeviceResponseDto.StatusHistoryItem.builder()
                .deviceStatusId(1)
                .code("DEV_DIS")
                .changedAt(LocalDateTime.of(2026, 5, 1, 10, 30))
                .build();
        when(deviceService.statusHistory(PROCTOR_ID, DEVICE_ID))
                .thenReturn(DeviceResponseDto.StatusHistory.of(List.of(item)));

        mockMvc.perform(get("/api/v1/web/device/500/status/history"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.statusHistory[0].code").value("DEV_DIS"));
    }

    @Test
    @DisplayName("기기 상태 이력 조회 시 device 미존재 → 404 DEVICE-001.")
    void statusHistory_DeviceNotFound_Returns404() throws Exception {
        when(deviceService.statusHistory(PROCTOR_ID, DEVICE_ID))
                .thenThrow(new BusinessException(ErrorCode.DEVICE_NOT_FOUND));

        mockMvc.perform(get("/api/v1/web/device/500/status/history"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("DEVICE-001"));
    }

    // ============================================================ AuthenticationPrincipal 주입 헬퍼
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
