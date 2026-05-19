package com.ssafy.anvi.app.domain.exam.controller;

import com.ssafy.anvi.app.domain.exam.service.ExamSseService;
import com.ssafy.anvi.app.global.security.jwt.CustomUserPrincipal;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class ExamSseControllerTest {

    private final ExamSseService examSseService = mock(ExamSseService.class);
    private final ExamSseController controller = new ExamSseController(examSseService);

    @Test
    @DisplayName("인증 시험 ID와 요청 시험 ID를 서비스에 전달한다")
    void subscribe_DelegatesToService() {
        CustomUserPrincipal principal = new CustomUserPrincipal(10, 1, "EXAMINEE");
        SseEmitter emitter = new SseEmitter();
        when(examSseService.subscribe(1, 2)).thenReturn(emitter);

        SseEmitter result = controller.subscribe(principal, 2);

        assertThat(result).isSameAs(emitter);
        verify(examSseService).subscribe(1, 2);
    }
}
