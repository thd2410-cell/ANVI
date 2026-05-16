package com.ssafy.anvi.app.domain.exam.service;

import com.ssafy.anvi.app.domain.exam.repository.ExamStatusRepository;
import com.ssafy.anvi.app.global.exception.BusinessException;
import com.ssafy.anvi.app.global.exception.ErrorCode;
import com.ssafy.anvi.app.global.sse.SseEmitterRegistry;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class ExamSseServiceImplTest {

    private final SseEmitterRegistry registry = mock(SseEmitterRegistry.class);
    private final ExamStatusRepository examStatusRepository = mock(ExamStatusRepository.class);
    private final ExamSseServiceImpl service = new ExamSseServiceImpl(registry, examStatusRepository);

    @Test
    @DisplayName("인증 시험 ID와 요청 시험 ID가 일치하면 SSE emitter를 등록한다")
    void subscribe_AllowsMatchingExam() {
        SseEmitter emitter = new SseEmitter();
        when(registry.register(1)).thenReturn(emitter);
        when(examStatusRepository.findTopByExamIdOrderByChangedAtDesc(1)).thenReturn(Optional.empty());

        SseEmitter result = service.subscribe(1, 1);

        assertThat(result).isSameAs(emitter);
        verify(registry).register(1);
    }

    @Test
    @DisplayName("인증 시험 ID와 요청 시험 ID가 다르면 SSE 구독을 거부한다")
    void subscribe_RejectsMismatchedExam() {
        assertThatThrownBy(() -> service.subscribe(1, 2))
                .isInstanceOf(BusinessException.class)
                .extracting("errorCode")
                .isEqualTo(ErrorCode.AUTH_FORBIDDEN);

        verify(registry, never()).register(2);
        verify(examStatusRepository, never()).findTopByExamIdOrderByChangedAtDesc(2);
    }
}
