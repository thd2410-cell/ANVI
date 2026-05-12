package com.ssafy.anvi.web.domain.exam.controller;

import com.ssafy.anvi.web.domain.exam.service.ExamSseService;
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
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(ExamSseController.class)
@AutoConfigureMockMvc(addFilters = false)
@Import({
        GlobalExceptionHandler.class,
        GlobalResponseHandler.class,
        ExamSseControllerTest.AuthenticationPrincipalResolverConfig.class
})
class ExamSseControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private ExamSseService examSseService;

    private static final Integer PROCTOR_ID = 1;
    private static final Integer EXAM_ID = 10;

    // ============================================================ GET /{examId}/events

    @Test
    @DisplayName("정상 요청 → examSseService.subscribe(userId, examId) 위임 1회 호출, 200 응답.")
    void subscribe_DelegatesToService() throws Exception {
        when(examSseService.subscribe(eq(PROCTOR_ID), eq(EXAM_ID)))
                .thenReturn(new SseEmitter(60_000L));  // 짧은 timeout — 테스트 종료 시 자동 정리

        mockMvc.perform(get("/api/v1/web/exam/{examId}/events", EXAM_ID))
                .andExpect(status().isOk());

        // 컨트롤러는 Service 위임 외 도메인 로직 0줄 — 호출 1회만 검증
        verify(examSseService, times(1)).subscribe(PROCTOR_ID, EXAM_ID);
    }

    @Test
    @DisplayName("Service 가 EXAM_NOT_FOUND throw → 404 + EXAM-001 응답.")
    void subscribe_ServiceThrowsExamNotFound_Returns404() throws Exception {
        when(examSseService.subscribe(eq(PROCTOR_ID), eq(EXAM_ID)))
                .thenThrow(new BusinessException(ErrorCode.EXAM_NOT_FOUND));

        mockMvc.perform(get("/api/v1/web/exam/{examId}/events", EXAM_ID))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.code").value("EXAM-001"));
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
