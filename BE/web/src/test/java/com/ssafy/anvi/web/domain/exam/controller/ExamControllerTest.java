package com.ssafy.anvi.web.domain.exam.controller;

import com.ssafy.anvi.web.domain.exam.dto.ExamRequestDto;
import com.ssafy.anvi.web.domain.exam.dto.ExamResponseDto;
import com.ssafy.anvi.web.domain.exam.type.ExamStatusCode;
import com.ssafy.anvi.web.domain.exam.service.ExamService;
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

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(ExamController.class)
@AutoConfigureMockMvc(addFilters = false)
@Import({
        GlobalExceptionHandler.class,
        GlobalResponseHandler.class,
        ExamControllerTest.AuthenticationPrincipalResolverConfig.class
})
class ExamControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private ExamService examService;

    private static final Integer PROCTOR_ID = 1;

    // ============================================================ POST /exam (3.1)
    @Test
    @DisplayName("시험 생성 성공 시 200 응답과 examId/accessUrl/createdAt 을 반환한다.")
    void create_Success() throws Exception {
        when(examService.createExam(eq(PROCTOR_ID), any())).thenReturn(
                ExamResponseDto.Created.builder()
                        .examId(10)
                        .title("중간고사")
                        .accessUrl("http://localhost:9090/exam/uuid-token")
                        .createdAt(LocalDateTime.of(2026, 4, 24, 10, 0))
                        .build()
        );

        mockMvc.perform(post("/api/v1/web/exam")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "title": "중간고사",
                                  "scheduledStart": "2026-05-01T09:00:00",
                                  "scheduledEnd": "2026-05-01T11:00:00",
                                  "maxExaminees": 100
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.examId").value(10))
                .andExpect(jsonPath("$.data.accessUrl").value("http://localhost:9090/exam/uuid-token"));
    }

    @Test
    @DisplayName("시험 생성 시 title이 비어 있으면 400 COMMON-002 (RequestBody 검증 실패)를 반환한다.")
    void create_BlankTitle_ReturnsCOMMON_002() throws Exception {
        mockMvc.perform(post("/api/v1/web/exam")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "title": "",
                                  "scheduledStart": "2026-05-01T09:00:00",
                                  "scheduledEnd": "2026-05-01T11:00:00",
                                  "maxExaminees": 100
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.code").value("COMMON-002"));
    }

    @Test
    @DisplayName("시험 생성 시 시작/종료 시각이 잘못되면 400 EXAM-003 을 반환한다.")
    void create_InvalidSchedule_ReturnsEXAM_003() throws Exception {
        when(examService.createExam(eq(PROCTOR_ID), any()))
                .thenThrow(new BusinessException(ErrorCode.EXAM_INVALID_SCHEDULE));

        mockMvc.perform(post("/api/v1/web/exam")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "title": "중간고사",
                                  "scheduledStart": "2026-05-01T11:00:00",
                                  "scheduledEnd": "2026-05-01T09:00:00",
                                  "maxExaminees": 100
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.code").value("EXAM-003"));
    }

    // ============================================================ GET /exam (cursor)
    @Test
    @DisplayName("시험 목록 조회(cursor) 성공 시 200 응답과 nextCursor/hasNext 를 반환한다.")
    void list_Success() throws Exception {
        ExamResponseDto.ExamInfo info = ExamResponseDto.ExamInfo.builder()
                .examId(10)
                .title("중간고사")
                .scheduledStart(LocalDateTime.of(2026, 5, 1, 9, 0))
                .scheduledEnd(LocalDateTime.of(2026, 5, 1, 11, 0))
                .currentStatus("SCHEDULED")
                .examineeCount(0)
                .build();

        when(examService.listCursor(eq(PROCTOR_ID), any(), any(), eq(20))).thenReturn(
                ExamResponseDto.ExamCursorList.of(List.of(info), "next-cursor-token")
        );

        mockMvc.perform(get("/api/v1/web/exam").param("limit", "20"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.items[0].currentStatus").value("SCHEDULED"))
                .andExpect(jsonPath("$.data.items[0].examineeCount").value(0))
                .andExpect(jsonPath("$.data.nextCursor").value("next-cursor-token"))
                .andExpect(jsonPath("$.data.hasNext").value(true));
    }

    @Test
    @DisplayName("시험 목록 조회 시 limit가 51 이상이면 400 COMMON-002 를 반환한다.")
    void list_LimitTooLarge_ReturnsCOMMON_002() throws Exception {
        mockMvc.perform(get("/api/v1/web/exam").param("limit", "51"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.code").value("COMMON-002"));
    }

    @Test
    @DisplayName("시험 목록 조회 시 service 가 EXAM-004 를 던지면 400 EXAM-004 로 매핑된다.")
    void list_InvalidStatusToken_ReturnsEXAM_004() throws Exception {
        // 파싱 자체는 service 책임 — controller 는 그대로 status 를 넘기고 예외만 surface 한다.
        when(examService.listCursor(eq(PROCTOR_ID), eq(List.of("FOO")), any(), anyInt()))
                .thenThrow(new BusinessException(ErrorCode.EXAM_INVALID_STATUS_CODE));

        mockMvc.perform(get("/api/v1/web/exam").param("status", "FOO"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("EXAM-004"));
    }

    // ============================================================ GET /exam/calendar
    @Test
    @DisplayName("달력 조회 성공 시 200 응답과 yearMonth/items 를 반환한다.")
    void calendar_Success() throws Exception {
        when(examService.getCalendar(eq(PROCTOR_ID), eq("2026-05"))).thenReturn(
                ExamResponseDto.Calendar.of("2026-05", List.of(
                        ExamResponseDto.CalendarItem.of(LocalDate.of(2026, 5, 1), "IN_PROGRESS")
                ))
        );

        mockMvc.perform(get("/api/v1/web/exam/calendar").param("yearMonth", "2026-05"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.yearMonth").value("2026-05"))
                .andExpect(jsonPath("$.data.items[0].date").value("2026-05-01"))
                .andExpect(jsonPath("$.data.items[0].currentStatus").value("IN_PROGRESS"));
    }

    @Test
    @DisplayName("달력 조회 시 yearMonth 형식 위반이면 400 COMMON-002 를 반환한다.")
    void calendar_PatternViolation_ReturnsCOMMON_002() throws Exception {
        mockMvc.perform(get("/api/v1/web/exam/calendar").param("yearMonth", "2026/05"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("COMMON-002"));
    }

    // ============================================================ GET /exam/by-date
    @Test
    @DisplayName("당일 조회 성공 시 200 응답과 페이징 메타데이터를 반환한다.")
    void byDate_Success() throws Exception {
        ExamResponseDto.ExamInfo info = ExamResponseDto.ExamInfo.builder()
                .examId(10)
                .title("중간고사")
                .scheduledStart(LocalDateTime.of(2026, 5, 1, 9, 0))
                .scheduledEnd(LocalDateTime.of(2026, 5, 1, 11, 0))
                .currentStatus("SCHEDULED")
                .examineeCount(0)
                .build();

        when(examService.listByDate(eq(PROCTOR_ID), eq(LocalDate.of(2026, 5, 1)), eq(0), eq(1)))
                .thenReturn(ExamResponseDto.ExamList.builder()
                        .totalElements(1)
                        .totalPages(1)
                        .isLast(true)
                        .exams(List.of(info))
                        .build());

        mockMvc.perform(get("/api/v1/web/exam/by-date")
                        .param("date", "2026-05-01")
                        .param("page", "0")
                        .param("size", "1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.totalElements").value(1))
                .andExpect(jsonPath("$.data.exams[0].currentStatus").value("SCHEDULED"));
    }

    @Test
    @DisplayName("당일 조회 시 size 가 51 이상이면 400 COMMON-002 를 반환한다.")
    void byDate_SizeTooLarge_ReturnsCOMMON_002() throws Exception {
        mockMvc.perform(get("/api/v1/web/exam/by-date")
                        .param("date", "2026-05-01")
                        .param("size", "51"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("COMMON-002"));
    }

    // ============================================================ GET /exam/{id} (3.3)
    @Test
    @DisplayName("시험 상세 조회 성공 시 200 응답과 currentStatus value 문자열을 반환한다.")
    void detail_Success() throws Exception {
        when(examService.getExamDetail(PROCTOR_ID, 10)).thenReturn(
                ExamResponseDto.Detail.builder()
                        .examId(10)
                        .title("중간고사")
                        .currentStatus("SCHEDULED")
                        .accessUrl("http://localhost:9090/exam/uuid-token")
                        .build()
        );

        mockMvc.perform(get("/api/v1/web/exam/10"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.examId").value(10))
                .andExpect(jsonPath("$.data.currentStatus").value("SCHEDULED"));
    }

    @Test
    @DisplayName("존재하지 않는 examId 조회 시 404 EXAM-001 을 반환한다.")
    void detail_NotFound_ReturnsEXAM_001() throws Exception {
        when(examService.getExamDetail(PROCTOR_ID, 999))
                .thenThrow(new BusinessException(ErrorCode.EXAM_NOT_FOUND));

        mockMvc.perform(get("/api/v1/web/exam/999"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.code").value("EXAM-001"));
    }

    @Test
    @DisplayName("다른 감독관의 시험 조회 시 404 EXAM-001 을 반환한다 (존재 여부 비공개 정책).")
    void detail_OtherProctor_ReturnsEXAM_001() throws Exception {
        // resource ID enumeration 방지: 타 감독관 시험도 NOT_FOUND 로 통일
        when(examService.getExamDetail(PROCTOR_ID, 10))
                .thenThrow(new BusinessException(ErrorCode.EXAM_NOT_FOUND));

        mockMvc.perform(get("/api/v1/web/exam/10"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.code").value("EXAM-001"));
    }

    // ============================================================ PATCH /exam/{id} (3.4)
    @Test
    @DisplayName("시험 수정 성공 시 200 응답과 examId/modifiedAt 을 반환한다.")
    void update_Success() throws Exception {
        when(examService.updateExam(eq(PROCTOR_ID), eq(10), any())).thenReturn(
                ExamResponseDto.Updated.builder()
                        .examId(10)
                        .modifiedAt(LocalDateTime.of(2026, 4, 24, 11, 0))
                        .build()
        );

        mockMvc.perform(patch("/api/v1/web/exam/10")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "title": "수정된 제목" }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.examId").value(10));
    }

    @Test
    @DisplayName("시험 수정 시 title이 공백뿐이면 @Pattern 위반으로 400 COMMON-002 를 반환한다.")
    void update_BlankTitle_ReturnsCOMMON_002() throws Exception {
        mockMvc.perform(patch("/api/v1/web/exam/10")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "title": "   " }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.code").value("COMMON-002"));
    }

    @Test
    @DisplayName("IN_PROGRESS 상태 시험 수정 시도 시 400 EXAM-006 을 반환한다.")
    void update_NotEditable_ReturnsEXAM_006() throws Exception {
        doThrow(new BusinessException(ErrorCode.EXAM_NOT_EDITABLE))
                .when(examService).updateExam(eq(PROCTOR_ID), eq(10), any());

        mockMvc.perform(patch("/api/v1/web/exam/10")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "title": "수정" }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.code").value("EXAM-006"));
    }

    // ============================================================ DELETE /exam/{id} (3.5)
    @Test
    @DisplayName("시험 삭제 성공 시 200 응답과 완료 메시지를 반환한다.")
    void delete_Success() throws Exception {
        when(examService.deleteExam(PROCTOR_ID, 10))
                .thenReturn(ExamResponseDto.Message.of("시험이 삭제되었습니다."));

        mockMvc.perform(delete("/api/v1/web/exam/10"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.message").value("시험이 삭제되었습니다."));
    }

    @Test
    @DisplayName("IN_PROGRESS 상태 시험 삭제 시도 시 400 EXAM-006 을 반환한다.")
    void delete_NotEditable_ReturnsEXAM_006() throws Exception {
        when(examService.deleteExam(PROCTOR_ID, 10))
                .thenThrow(new BusinessException(ErrorCode.EXAM_NOT_EDITABLE));

        mockMvc.perform(delete("/api/v1/web/exam/10"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("EXAM-006"));
    }

    // ============================================================ POST /exam/{id}/status (3.6)
    @Test
    @DisplayName("상태 변경 성공 시 200 응답과 statusCode/changedAt 을 반환한다.")
    void changeStatus_Success() throws Exception {
        when(examService.changeStatus(eq(PROCTOR_ID), eq(10), any())).thenReturn(
                ExamResponseDto.StatusChanged.builder()
                        .examId(10)
                        .statusCode(ExamStatusCode.IN_PROGRESS.dbCode())
                        .changedAt(LocalDateTime.of(2026, 5, 1, 9, 0))
                        .build()
        );

        mockMvc.perform(post("/api/v1/web/exam/10/status")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "code": "EXM_PRG" }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.statusCode").value("EXM_PRG"));
    }

    @Test
    @DisplayName("상태 변경 시 코드 형식이 맞지 않으면 400 COMMON-002 (@Pattern 검증)를 반환한다.")
    void changeStatus_PatternViolation_ReturnsCOMMON_002() throws Exception {
        mockMvc.perform(post("/api/v1/web/exam/10/status")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "code": "FOO_BAR" }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("COMMON-002"));
    }

    @Test
    @DisplayName("상태 변경 시 코드 형식은 맞지만 정의되지 않은 값이면 400 EXAM-004 를 반환한다.")
    void changeStatus_UndefinedCode_ReturnsEXAM_004() throws Exception {
        when(examService.changeStatus(eq(PROCTOR_ID), eq(10), any()))
                .thenThrow(new BusinessException(ErrorCode.EXAM_INVALID_STATUS_CODE));

        mockMvc.perform(post("/api/v1/web/exam/10/status")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "code": "EXM_XYZ" }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("EXAM-004"));
    }

    @Test
    @DisplayName("허용되지 않은 상태 전이 시도 시 400 EXAM-005 를 반환한다.")
    void changeStatus_InvalidTransition_ReturnsEXAM_005() throws Exception {
        when(examService.changeStatus(eq(PROCTOR_ID), eq(10), any()))
                .thenThrow(new BusinessException(ErrorCode.EXAM_INVALID_STATUS_TRANSITION));

        mockMvc.perform(post("/api/v1/web/exam/10/status")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "code": "EXM_PRG" }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("EXAM-005"));
    }

    // ============================================================ GET /exam/{id}/status/history (3.7)
    @Test
    @DisplayName("상태 이력 조회 성공 시 200 응답과 최신순 이력 목록을 반환한다.")
    void statusHistory_Success() throws Exception {
        ExamResponseDto.StatusHistoryItem item = ExamResponseDto.StatusHistoryItem.builder()
                .examStatusId(1)
                .code(ExamStatusCode.SCHEDULED.dbCode())
                .changedAt(LocalDateTime.of(2026, 4, 24, 10, 0))
                .build();

        when(examService.getStatusHistory(PROCTOR_ID, 10))
                .thenReturn(ExamResponseDto.StatusHistory.of(List.of(item)));

        mockMvc.perform(get("/api/v1/web/exam/10/status/history"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.statusHistory[0].code").value("EXM_SCH"))
                .andExpect(jsonPath("$.data.statusHistory[0].examStatusId").value(1));
    }

    // ============================================================ GET /exam/{id}/dashboard (3.8)
    @Test
    @DisplayName("시험 대시보드 조회 성공 시 200 응답과 examineeCounts/detectionCounts 를 반환한다.")
    void dashboard_Success() throws Exception {
        ExamResponseDto.ExamSnapshot examSnapshot = ExamResponseDto.ExamSnapshot.builder()
                .examId(10)
                .title("SSAFY 알고리즘 테스트")
                .scheduledStart(LocalDateTime.of(2026, 4, 28, 14, 0))
                .scheduledEnd(LocalDateTime.of(2026, 4, 28, 16, 0))
                .currentStatus("IN_PROGRESS")
                .build();
        ExamResponseDto.ExamineeCounts examineeCounts = ExamResponseDto.ExamineeCounts.of(
                48L, 1L, 45L, 0L, 0L, 2L);
        ExamResponseDto.DetectionCounts detectionCounts = ExamResponseDto.DetectionCounts.of(
                3L, 4L, 5L, 1L, 1L);
        when(examService.dashboard(PROCTOR_ID, 10)).thenReturn(
                ExamResponseDto.Dashboard.of(examSnapshot, examineeCounts, detectionCounts));

        mockMvc.perform(get("/api/v1/web/exam/10/dashboard"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.exam.examId").value(10))
                .andExpect(jsonPath("$.data.examineeCounts.total").value(48))
                .andExpect(jsonPath("$.data.examineeCounts.connected").value(45))
                .andExpect(jsonPath("$.data.examineeCounts.disconnected").value(2))
                .andExpect(jsonPath("$.data.detectionCounts.total").value(7))
                .andExpect(jsonPath("$.data.detectionCounts.pending").value(5));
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
                public Object resolveArgument(
                        MethodParameter parameter,
                        ModelAndViewContainer mavContainer,
                        NativeWebRequest webRequest,
                        WebDataBinderFactory binderFactory
                ) {
                    return new CustomUserPrincipal(PROCTOR_ID, "PROCTOR");
                }
            });
        }
    }
}
