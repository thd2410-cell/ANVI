package com.ssafy.anvi.web.domain.detection.controller;

import com.ssafy.anvi.web.domain.detection.dto.DetectionLogResponseDto;
import com.ssafy.anvi.web.domain.detection.service.DetectionLogService;
import com.ssafy.anvi.web.domain.detection.type.DetectionType;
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
import org.springframework.http.MediaType;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.bind.support.WebDataBinderFactory;
import org.springframework.web.context.request.NativeWebRequest;
import org.springframework.web.method.support.HandlerMethodArgumentResolver;
import org.springframework.web.method.support.ModelAndViewContainer;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(DetectionLogController.class)
@AutoConfigureMockMvc(addFilters = false)
@Import({
        GlobalExceptionHandler.class,
        GlobalResponseHandler.class,
        DetectionLogControllerTest.AuthenticationPrincipalResolverConfig.class
})
class DetectionLogControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private DetectionLogService detectionLogService;

    private static final Integer PROCTOR_ID = 1;
    private static final Integer LOG_ID = 1000;

    // ============================================================ 5.1 GET /detection-log
    @Test
    @DisplayName("목록 조회 성공 시 200 응답과 totalElements/logs 배열을 반환한다.")
    void list_Success() throws Exception {
        DetectionLogResponseDto.LogInfo info = DetectionLogResponseDto.LogInfo.builder()
                .logId(LOG_ID)
                .examineeId(100)
                .detectedAt(LocalDateTime.of(2026, 4, 20, 10, 15))
                .detectionType(DetectionType.SUSPICIOUS)
                .vlmScenario("PHN_001")
                .confidence(new BigDecimal("0.9345"))
                .imageUrl("https://s3.../img.jpg")
                .verdict(null)
                .build();
        DetectionLogResponseDto.LogList resp = DetectionLogResponseDto.LogList.builder()
                .totalElements(1L).totalPages(1).isLast(true)
                .logs(List.of(info))
                .build();
        when(detectionLogService.list(eq(PROCTOR_ID), any(), eq(10), any(), any(), eq(0), eq(20))).thenReturn(resp);

        mockMvc.perform(get("/api/v1/web/detection-log").param("examId", "10"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.totalElements").value(1))
                .andExpect(jsonPath("$.data.logs[0].vlmScenario").value("PHN_001"))
                .andExpect(jsonPath("$.data.logs[0].verdict").doesNotExist());
    }

    @Test
    @DisplayName("목록 조회 시 page 가 음수면 400 COMMON-002.")
    void list_NegativePage_ReturnsCOMMON_002() throws Exception {
        mockMvc.perform(get("/api/v1/web/detection-log").param("page", "-1").param("examId", "10"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("COMMON-002"));
    }

    @Test
    @DisplayName("목록 조회 시 examineeId/examId 둘 다 없으면 service 가 DETECTION-003 throw → 400.")
    void list_BothFiltersNull_ReturnsDETECTION_003() throws Exception {
        when(detectionLogService.list(eq(PROCTOR_ID), eq(null), eq(null), any(), any(), anyInt(), anyInt()))
                .thenThrow(new BusinessException(ErrorCode.DETECTION_FILTER_REQUIRED));

        mockMvc.perform(get("/api/v1/web/detection-log"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("DETECTION-003"));
    }

    @Test
    @DisplayName("목록 조회 시 verdict=pending 파라미터가 service 까지 전달된다.")
    void list_VerdictPending_DelegatesToService() throws Exception {
        DetectionLogResponseDto.LogList resp = DetectionLogResponseDto.LogList.builder()
                .totalElements(0L).totalPages(0).isLast(true).logs(List.of()).build();
        when(detectionLogService.list(eq(PROCTOR_ID), any(), eq(10), any(), eq("pending"), eq(0), eq(20)))
                .thenReturn(resp);

        mockMvc.perform(get("/api/v1/web/detection-log")
                        .param("examId", "10")
                        .param("verdict", "pending"))
                .andExpect(status().isOk());
    }

    @Test
    @DisplayName("목록 조회 시 알 수 없는 verdict 값이면 service 가 INVALID_INPUT_VALUE → 400 COMMON-002.")
    void list_VerdictInvalid_ReturnsCOMMON_002() throws Exception {
        when(detectionLogService.list(eq(PROCTOR_ID), any(), eq(10), any(), eq("foo"), anyInt(), anyInt()))
                .thenThrow(new BusinessException(ErrorCode.INVALID_INPUT_VALUE));

        mockMvc.perform(get("/api/v1/web/detection-log")
                        .param("examId", "10")
                        .param("verdict", "foo"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("COMMON-002"));
    }

    // ============================================================ 5.2 GET /detection-log/{logId}
    @Test
    @DisplayName("상세 조회 성공 시 200 응답에 rawInference 포함.")
    void detail_Success() throws Exception {
        DetectionLogResponseDto.Detail resp = DetectionLogResponseDto.Detail.builder()
                .logId(LOG_ID)
                .examineeId(100)
                .detectedAt(LocalDateTime.of(2026, 4, 20, 10, 15))
                .detectionType(DetectionType.CHEATING)
                .vlmResult("응시자가 스마트폰을 조작하고 있습니다.")
                .vlmScenario("PHN_001")
                .confidence(new BigDecimal("0.9800"))
                .imageUrl("https://s3.../img.jpg")
                .rawInference("{\"detected_objects\":[]}")
                .verdict(true)
                .createdAt(LocalDateTime.of(2026, 4, 20, 10, 15, 1))
                .build();
        when(detectionLogService.detail(PROCTOR_ID, LOG_ID)).thenReturn(resp);

        mockMvc.perform(get("/api/v1/web/detection-log/" + LOG_ID))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.logId").value(LOG_ID))
                .andExpect(jsonPath("$.data.rawInference").value("{\"detected_objects\":[]}"))
                .andExpect(jsonPath("$.data.verdict").value(true));
    }

    @Test
    @DisplayName("상세 조회 시 미존재면 404 DETECTION-001.")
    void detail_NotFound_Returns404() throws Exception {
        when(detectionLogService.detail(PROCTOR_ID, LOG_ID))
                .thenThrow(new BusinessException(ErrorCode.DETECTION_NOT_FOUND));

        mockMvc.perform(get("/api/v1/web/detection-log/" + LOG_ID))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("DETECTION-001"));
    }

    // ============================================================ 5.3 PATCH /detection-log/{logId}/verdict
    @Test
    @DisplayName("판정 성공 시 200 응답과 verdict/modifiedAt 을 반환한다.")
    void verdict_Success() throws Exception {
        DetectionLogResponseDto.VerdictUpdated resp = DetectionLogResponseDto.VerdictUpdated.builder()
                .logId(LOG_ID).verdict(true)
                .modifiedAt(LocalDateTime.of(2026, 4, 20, 11, 0))
                .build();
        when(detectionLogService.updateVerdict(eq(PROCTOR_ID), eq(LOG_ID), any())).thenReturn(resp);

        mockMvc.perform(patch("/api/v1/web/detection-log/" + LOG_ID + "/verdict")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "verdict": true }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.verdict").value(true))
                .andExpect(jsonPath("$.data.logId").value(LOG_ID));
    }

    @Test
    @DisplayName("판정 시 verdict 누락이면 400 COMMON-002 (Bean Validation 실패).")
    void verdict_MissingVerdict_ReturnsCOMMON_002() throws Exception {
        mockMvc.perform(patch("/api/v1/web/detection-log/" + LOG_ID + "/verdict")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("COMMON-002"));
    }

    @Test
    @DisplayName("판정 시 미존재 로그면 404 DETECTION-001.")
    void verdict_NotFound_Returns404() throws Exception {
        when(detectionLogService.updateVerdict(eq(PROCTOR_ID), eq(LOG_ID), any()))
                .thenThrow(new BusinessException(ErrorCode.DETECTION_NOT_FOUND));

        mockMvc.perform(patch("/api/v1/web/detection-log/" + LOG_ID + "/verdict")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "verdict": false }
                                """))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("DETECTION-001"));
    }

    // ============================================================ 5.5 GET /detection-log/{logId}/status/history
    @Test
    @DisplayName("상태 이력 조회 성공 시 200 응답과 raw code (DET_PND/CFM/FPS) 그대로 반환.")
    void statusHistory_Success() throws Exception {
        DetectionLogResponseDto.StatusHistoryItem item = DetectionLogResponseDto.StatusHistoryItem.builder()
                .detectionStatusId(1).code("DET_CFM")
                .changedAt(LocalDateTime.of(2026, 4, 20, 11, 0))
                .build();
        when(detectionLogService.statusHistory(PROCTOR_ID, LOG_ID))
                .thenReturn(DetectionLogResponseDto.StatusHistory.of(List.of(item)));

        mockMvc.perform(get("/api/v1/web/detection-log/" + LOG_ID + "/status/history"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.statusHistory[0].code").value("DET_CFM"));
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
