package com.ssafy.anvi.web.domain.report.controller;

import com.ssafy.anvi.web.domain.report.dto.ReportResponseDto;
import com.ssafy.anvi.web.domain.report.service.ReportService;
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
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * ReportController 의 POST /api/v1/web/exam/{examId}/report 동작 검증.
 * 401 케이스는 별도 security integration test 의 책임 — 본 controller 테스트에서는 제외.
 */
@WebMvcTest(ReportController.class)
@AutoConfigureMockMvc(addFilters = false)
@Import({
        GlobalExceptionHandler.class,
        GlobalResponseHandler.class,
        ReportControllerTest.AuthenticationPrincipalResolverConfig.class
})
class ReportControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private ReportService reportService;

    private static final Integer PROCTOR_ID = 1;
    private static final Integer EXAM_ID = 5;

    @Test
    @DisplayName("정상 발송 시 200 + dispatchedCount / startedAt 반환.")
    void dispatch_Success() throws Exception {
        ReportResponseDto.Dispatched resp = ReportResponseDto.Dispatched.of(
                EXAM_ID, 5, LocalDateTime.of(2026, 5, 1, 16, 30));
        when(reportService.dispatch(PROCTOR_ID, EXAM_ID)).thenReturn(resp);

        mockMvc.perform(post("/api/v1/web/exam/5/report"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.examId").value(EXAM_ID))
                .andExpect(jsonPath("$.data.dispatchedCount").value(5));
    }

    @Test
    @DisplayName("시험 미존재 → 404 EXAM-001.")
    void dispatch_ExamNotFound_Returns404() throws Exception {
        when(reportService.dispatch(PROCTOR_ID, EXAM_ID))
                .thenThrow(new BusinessException(ErrorCode.EXAM_NOT_FOUND));

        mockMvc.perform(post("/api/v1/web/exam/5/report"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("EXAM-001"));
    }

    @Test
    @DisplayName("시험이 COMPLETED 아님 → 409 REPORT-001.")
    void dispatch_NotCompleted_Returns409() throws Exception {
        when(reportService.dispatch(PROCTOR_ID, EXAM_ID))
                .thenThrow(new BusinessException(ErrorCode.REPORT_EXAM_NOT_COMPLETED));

        mockMvc.perform(post("/api/v1/web/exam/5/report"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("REPORT-001"));
    }

    @Test
    @DisplayName("응시자 0명 → 400 REPORT-002.")
    void dispatch_NoExaminees_Returns400() throws Exception {
        when(reportService.dispatch(PROCTOR_ID, EXAM_ID))
                .thenThrow(new BusinessException(ErrorCode.REPORT_NO_EXAMINEES));

        mockMvc.perform(post("/api/v1/web/exam/5/report"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("REPORT-002"));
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
