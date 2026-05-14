package com.ssafy.anvi.web.domain.examinee.controller;

import com.ssafy.anvi.web.domain.examinee.dto.ExamineeResponseDto;
import com.ssafy.anvi.web.domain.examinee.service.ExamineeService;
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

import java.time.LocalDateTime;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(ExamineeController.class)
@AutoConfigureMockMvc(addFilters = false)
@Import({
        GlobalExceptionHandler.class,
        GlobalResponseHandler.class,
        ExamineeControllerTest.AuthenticationPrincipalResolverConfig.class
})
class ExamineeControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private ExamineeService examineeService;

    private static final Integer PROCTOR_ID = 1;
    private static final Integer EXAM_ID = 10;
    private static final Integer EXAMINEE_ID = 100;

    // ============================================================ 4.1 POST /exam/{id}/examinee
    @Test
    @DisplayName("응시자 등록 성공 시 200 응답과 examineeId/pinCode 를 반환한다.")
    void register_Success() throws Exception {
        when(examineeService.register(eq(PROCTOR_ID), eq(EXAM_ID), any())).thenReturn(
                ExamineeResponseDto.Created.builder()
                        .examineeId(EXAMINEE_ID)
                        .name("홍길동")
                        .pinCode("482931")
                        .createdAt(LocalDateTime.of(2026, 4, 28, 10, 0))
                        .build()
        );

        mockMvc.perform(post("/api/v1/web/exam/10/examinee")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "name": "홍길동", "email": "hong@ssafy.com" }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.examineeId").value(100))
                .andExpect(jsonPath("$.data.pinCode").value("482931"));
    }

    @Test
    @DisplayName("응시자 등록 시 name 누락이면 400 COMMON-002 (Bean Validation 실패).")
    void register_MissingName_ReturnsCOMMON_002() throws Exception {
        mockMvc.perform(post("/api/v1/web/exam/10/examinee")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "email": "hong@ssafy.com" }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("COMMON-002"));
    }

    @Test
    @DisplayName("응시자 등록 시 종료/취소된 시험이면 400 EXAMINEE-004 으로 매핑.")
    void register_NotRegistrable_ReturnsEXAMINEE_004() throws Exception {
        when(examineeService.register(eq(PROCTOR_ID), eq(EXAM_ID), any()))
                .thenThrow(new BusinessException(ErrorCode.EXAMINEE_EXAM_NOT_REGISTRABLE));

        mockMvc.perform(post("/api/v1/web/exam/10/examinee")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "name": "홍", "email": "h@s.com" }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("EXAMINEE-004"));
    }

    @Test
    @DisplayName("응시자 등록 시 이메일 중복이면 409 EXAMINEE-006 으로 매핑.")
    void register_DuplicateEmail_ReturnsEXAMINEE_006() throws Exception {
        when(examineeService.register(eq(PROCTOR_ID), eq(EXAM_ID), any()))
                .thenThrow(new BusinessException(ErrorCode.EXAMINEE_DUPLICATE_EMAIL));

        mockMvc.perform(post("/api/v1/web/exam/10/examinee")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "name": "홍길동", "email": "hong@ssafy.com" }
                                """))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.code").value("EXAMINEE-006"));
    }

    // ============================================================ 4.4 GET /exam/{id}/examinee
    @Test
    @DisplayName("응시자 목록 조회 성공 시 200 응답과 totalElements/examinees 배열을 반환한다.")
    void list_Success() throws Exception {
        ExamineeResponseDto.ExamineeInfo info = ExamineeResponseDto.ExamineeInfo.builder()
                .examineeId(EXAMINEE_ID)
                .name("홍")
                .email("h@s.com")
                .currentStatus("REGISTERED")
                .precheckDone(true)
                .build();
        ExamineeResponseDto.ExamineeList resp = ExamineeResponseDto.ExamineeList.builder()
                .totalElements(1L)
                .totalPages(1)
                .isLast(true)
                .examinees(List.of(info))
                .build();
        when(examineeService.list(eq(PROCTOR_ID), eq(EXAM_ID), eq(0), eq(20))).thenReturn(resp);

        mockMvc.perform(get("/api/v1/web/exam/10/examinee"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.totalElements").value(1))
                .andExpect(jsonPath("$.data.examinees[0].currentStatus").value("REGISTERED"))
                .andExpect(jsonPath("$.data.examinees[0].precheckDone").value(true));
    }

    @Test
    @DisplayName("응시자 목록 조회 시 page 가 음수면 400 COMMON-002.")
    void list_NegativePage_ReturnsCOMMON_002() throws Exception {
        mockMvc.perform(get("/api/v1/web/exam/10/examinee").param("page", "-1"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("COMMON-002"));
    }

    // ============================================================ 4.5 GET /examinee/{id}
    @Test
    @DisplayName("응시자 상세 조회 시 device, precheck 가 null 이어도 200 으로 정상 응답한다.")
    void detail_Success_DeviceAndPrecheckNull() throws Exception {
        ExamineeResponseDto.Detail resp = ExamineeResponseDto.Detail.builder()
                .examineeId(EXAMINEE_ID)
                .name("홍")
                .email("h@s.com")
                .currentStatus("REGISTERED")
                .device(null)
                .precheck(null)
                .build();
        when(examineeService.detail(PROCTOR_ID, EXAMINEE_ID)).thenReturn(resp);

        mockMvc.perform(get("/api/v1/web/examinee/100"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.examineeId").value(100))
                .andExpect(jsonPath("$.data.device").doesNotExist())
                .andExpect(jsonPath("$.data.precheck").doesNotExist());
    }

    @Test
    @DisplayName("응시자 상세 조회 시 device, precheck 가 모두 채워진 케이스를 200 으로 반환한다.")
    void detail_Success_DeviceAndPrecheckFilled() throws Exception {
        ExamineeResponseDto.DeviceInfo device = ExamineeResponseDto.DeviceInfo.builder()
                .deviceModel("Galaxy S24")
                .osVersion("Android 14")
                .appVersion("1.2.3")
                .aiDelegate("NPU")
                .deviceInfo("{\"battery\":85}")
                .lastHeartbeat(LocalDateTime.of(2026, 5, 1, 10, 0))
                .build();
        ExamineeResponseDto.PrecheckInfo precheck = ExamineeResponseDto.PrecheckInfo.builder()
                .identityVerified(true)
                .environmentVerified(true)
                .cameraPositionVerified(true)
                .batteryOptimizationOff(true)
                .allPassed(true)
                .build();
        ExamineeResponseDto.Detail resp = ExamineeResponseDto.Detail.builder()
                .examineeId(EXAMINEE_ID)
                .name("홍")
                .email("h@s.com")
                .currentStatus("CONNECTED")
                .device(device)
                .precheck(precheck)
                .build();
        when(examineeService.detail(PROCTOR_ID, EXAMINEE_ID)).thenReturn(resp);

        mockMvc.perform(get("/api/v1/web/examinee/100"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.examineeId").value(100))
                .andExpect(jsonPath("$.data.device.deviceModel").value("Galaxy S24"))
                .andExpect(jsonPath("$.data.device.aiDelegate").value("NPU"))
                .andExpect(jsonPath("$.data.precheck.identityVerified").value(true))
                .andExpect(jsonPath("$.data.precheck.allPassed").value(true));
    }

    @Test
    @DisplayName("응시자 상세 조회 시 service 가 EXAMINEE-001 을 던지면 404.")
    void detail_NotFound_Returns404() throws Exception {
        when(examineeService.detail(PROCTOR_ID, EXAMINEE_ID))
                .thenThrow(new BusinessException(ErrorCode.EXAMINEE_NOT_FOUND));

        mockMvc.perform(get("/api/v1/web/examinee/100"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("EXAMINEE-001"));
    }

    // ============================================================ 4.2 PATCH /examinee/{id}
    @Test
    @DisplayName("응시자 수정 시 잘못된 이메일이면 400 COMMON-002.")
    void update_InvalidEmail_ReturnsCOMMON_002() throws Exception {
        mockMvc.perform(patch("/api/v1/web/examinee/100")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "email": "not-an-email" }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("COMMON-002"));
    }

    @Test
    @DisplayName("응시자 수정 시 name 이 공백/빈 문자열이면 400 COMMON-002 (@Pattern 위반).")
    void update_BlankName_ReturnsCOMMON_002() throws Exception {
        mockMvc.perform(patch("/api/v1/web/examinee/100")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "name": "   " }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("COMMON-002"));
    }

    @Test
    @DisplayName("응시자 수정 시 email 이 빈 문자열이면 400 COMMON-002.")
    void update_EmptyEmail_ReturnsCOMMON_002() throws Exception {
        mockMvc.perform(patch("/api/v1/web/examinee/100")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "email": "" }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("COMMON-002"));
    }

    @Test
    @DisplayName("응시자 수정 시 이메일 중복이면 409 EXAMINEE-006 으로 매핑.")
    void update_DuplicateEmail_ReturnsEXAMINEE_006() throws Exception {
        when(examineeService.update(eq(PROCTOR_ID), eq(EXAMINEE_ID), any()))
                .thenThrow(new BusinessException(ErrorCode.EXAMINEE_DUPLICATE_EMAIL));

        mockMvc.perform(patch("/api/v1/web/examinee/100")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "email": "dup@ssafy.com" }
                                """))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("EXAMINEE-006"));
    }

    @Test
    @DisplayName("응시자 수정 성공 시 200 응답.")
    void update_Success() throws Exception {
        when(examineeService.update(eq(PROCTOR_ID), eq(EXAMINEE_ID), any())).thenReturn(
                ExamineeResponseDto.Updated.builder()
                        .examineeId(EXAMINEE_ID)
                        .modifiedAt(LocalDateTime.of(2026, 4, 28, 11, 0))
                        .build()
        );

        mockMvc.perform(patch("/api/v1/web/examinee/100")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "name": "이몽룡" }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.examineeId").value(100));
    }

    // ============================================================ 4.3 POST /examinee/{id}/pin
    @Test
    @DisplayName("PIN 재발급 성공 시 200 응답과 새 pinCode 를 반환한다.")
    void reissuePin_Success() throws Exception {
        when(examineeService.reissuePin(PROCTOR_ID, EXAMINEE_ID)).thenReturn(
                ExamineeResponseDto.PinReissued.builder()
                        .examineeId(EXAMINEE_ID)
                        .pinCode("719283")
                        .createdAt(LocalDateTime.of(2026, 4, 28, 12, 0))
                        .build()
        );

        mockMvc.perform(post("/api/v1/web/examinee/100/pin"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.pinCode").value("719283"));
    }

    // ============================================================ 4.6 DELETE /examinee/{id}
    @Test
    @DisplayName("응시자 삭제 성공 시 200 응답과 안내 메시지를 반환한다.")
    void delete_Success() throws Exception {
        when(examineeService.delete(PROCTOR_ID, EXAMINEE_ID))
                .thenReturn(ExamineeResponseDto.Message.of("응시자가 삭제되었습니다."));

        mockMvc.perform(delete("/api/v1/web/examinee/100"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.message").value("응시자가 삭제되었습니다."));
    }

    // ============================================================ 4.7 GET /examinee/{id}/status/history
    @Test
    @DisplayName("상태 이력 조회 성공 시 200 응답과 raw code 를 그대로 반환한다.")
    void statusHistory_Success() throws Exception {
        ExamineeResponseDto.StatusHistoryItem item = ExamineeResponseDto.StatusHistoryItem.builder()
                .examineeStatusId(1)
                .code("TKR_REG")
                .changedAt(LocalDateTime.of(2026, 4, 28, 10, 0))
                .build();
        when(examineeService.statusHistory(PROCTOR_ID, EXAMINEE_ID))
                .thenReturn(ExamineeResponseDto.StatusHistory.of(List.of(item)));

        mockMvc.perform(get("/api/v1/web/examinee/100/status/history"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.statusHistory[0].code").value("TKR_REG"));
    }

    // ============================================================ 4.8 GET /examinee/{id}/dashboard
    @Test
    @DisplayName("응시자 대시보드 조회 성공 시 200 응답과 examinee/exam/detectionStats 를 반환한다.")
    void dashboard_Success() throws Exception {
        ExamineeResponseDto.ExamineeSnapshot examineeSnapshot = ExamineeResponseDto.ExamineeSnapshot.builder()
                .examineeId(EXAMINEE_ID)
                .name("이OO")
                .currentStatus("CONNECTED")
                .connectedAt(LocalDateTime.of(2026, 4, 10, 13, 52))
                .deviceConnectionStatus(null)
                .build();
        ExamineeResponseDto.ExamSnapshot examSnapshot = ExamineeResponseDto.ExamSnapshot.builder()
                .examId(EXAM_ID)
                .title("SSAFY 알고리즘 테스트")
                .scheduledStart(LocalDateTime.of(2026, 4, 10, 14, 0))
                .scheduledEnd(LocalDateTime.of(2026, 4, 10, 16, 0))
                .currentStatus("IN_PROGRESS")
                .build();
        ExamineeResponseDto.DetectionStats stats = ExamineeResponseDto.DetectionStats.of(
                5L,
                ExamineeResponseDto.DetectionTypeCount.of(2L, 3L),
                ExamineeResponseDto.VerdictCount.of(4L, 1L, 0L),
                List.of(ExamineeResponseDto.VlmScenarioCount.of("PHN_001", 1L)));
        when(examineeService.dashboard(PROCTOR_ID, EXAMINEE_ID))
                .thenReturn(ExamineeResponseDto.Dashboard.of(examineeSnapshot, examSnapshot, stats));

        mockMvc.perform(get("/api/v1/web/examinee/100/dashboard"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.examinee.name").value("이OO"))
                .andExpect(jsonPath("$.data.examinee.currentStatus").value("CONNECTED"))
                .andExpect(jsonPath("$.data.exam.currentStatus").value("IN_PROGRESS"))
                .andExpect(jsonPath("$.data.detectionStats.total").value(5))
                .andExpect(jsonPath("$.data.detectionStats.byType.cheating").value(2))
                .andExpect(jsonPath("$.data.detectionStats.byVerdict.pending").value(4));
    }

    @Test
    @DisplayName("응시자 대시보드 조회 시 미존재면 404 EXAMINEE-001.")
    void dashboard_NotFound_Returns404() throws Exception {
        when(examineeService.dashboard(PROCTOR_ID, EXAMINEE_ID))
                .thenThrow(new BusinessException(ErrorCode.EXAMINEE_NOT_FOUND));

        mockMvc.perform(get("/api/v1/web/examinee/100/dashboard"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("EXAMINEE-001"));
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
