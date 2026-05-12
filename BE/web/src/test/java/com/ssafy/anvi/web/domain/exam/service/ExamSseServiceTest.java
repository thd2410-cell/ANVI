package com.ssafy.anvi.web.domain.exam.service;

import com.ssafy.anvi.web.domain.exam.entity.Exam;
import com.ssafy.anvi.web.domain.exam.repository.ExamRepository;
import com.ssafy.anvi.web.domain.proctor.entity.Proctor;
import com.ssafy.anvi.web.global.exception.BusinessException;
import com.ssafy.anvi.web.global.exception.ErrorCode;
import com.ssafy.anvi.web.global.sse.SseEmitterRegistry;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.io.IOException;
import java.lang.reflect.Field;
import java.time.LocalDateTime;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;

@ExtendWith(MockitoExtension.class)
class ExamSseServiceTest {

    @Mock private ExamRepository examRepository;
    @Mock private SseEmitterRegistry registry;

    @InjectMocks
    private ExamSseService examSseService;

    private static final Integer PROCTOR_ID = 1;
    private static final Integer OTHER_PROCTOR_ID = 99;
    private static final Integer EXAM_ID = 10;

    // ============================================================ subscribe

    @Test
    @DisplayName("examRepository 가 empty → EXAM_NOT_FOUND, registry.register 미호출.")
    void subscribe_ExamNotFound_ThrowsAndDoesNotRegister() {
        given(examRepository.findByIdAndDeletedFalse(EXAM_ID)).willReturn(Optional.empty());

        assertThatThrownBy(() -> examSseService.subscribe(PROCTOR_ID, EXAM_ID))
                .isInstanceOf(BusinessException.class)
                .extracting("errorCode").isEqualTo(ErrorCode.EXAM_NOT_FOUND);

        verify(registry, never()).register(any());
    }

    @Test
    @DisplayName("타 감독관 시험 → EXAM_NOT_FOUND (정보 노출 방지), registry.register 미호출.")
    void subscribe_OtherProctorOwns_ThrowsAndDoesNotRegister() {
        Exam exam = examWithProctorId(EXAM_ID, OTHER_PROCTOR_ID);
        given(examRepository.findByIdAndDeletedFalse(EXAM_ID)).willReturn(Optional.of(exam));

        assertThatThrownBy(() -> examSseService.subscribe(PROCTOR_ID, EXAM_ID))
                .isInstanceOf(BusinessException.class)
                .extracting("errorCode").isEqualTo(ErrorCode.EXAM_NOT_FOUND);

        verify(registry, never()).register(any());
    }

    @Test
    @DisplayName("정상 경로 → registry.register 1회 호출 + emitter.send (CONNECTED) 1회 호출.")
    void subscribe_Success_RegistersAndSendsConnected() throws IOException {
        Exam exam = examWithProctorId(EXAM_ID, PROCTOR_ID);
        given(examRepository.findByIdAndDeletedFalse(EXAM_ID)).willReturn(Optional.of(exam));

        SseEmitter emitter = org.mockito.Mockito.mock(SseEmitter.class);
        given(registry.register(EXAM_ID)).willReturn(emitter);

        SseEmitter result = examSseService.subscribe(PROCTOR_ID, EXAM_ID);

        assertThat(result).isSameAs(emitter);
        verify(registry, times(1)).register(EXAM_ID);
        verify(emitter, times(1)).send(any(SseEmitter.SseEventBuilder.class));
        verify(emitter, never()).completeWithError(any());
    }

    @Test
    @DisplayName("초기 이벤트 send 시 IOException → emitter.completeWithError 호출, 메서드는 emitter 반환.")
    void subscribe_SendThrowsIOException_CompletesWithError() throws IOException {
        Exam exam = examWithProctorId(EXAM_ID, PROCTOR_ID);
        given(examRepository.findByIdAndDeletedFalse(EXAM_ID)).willReturn(Optional.of(exam));

        SseEmitter emitter = org.mockito.Mockito.mock(SseEmitter.class);
        given(registry.register(EXAM_ID)).willReturn(emitter);
        IOException ioe = new IOException("broken pipe");
        doThrow(ioe).when(emitter).send(any(SseEmitter.SseEventBuilder.class));

        SseEmitter result = examSseService.subscribe(PROCTOR_ID, EXAM_ID);

        assertThat(result).isSameAs(emitter);  // 상위 호출자에는 정상 반환
        verify(emitter, times(1)).completeWithError(ioe);
    }

    // ============================================================ helpers

    /**
     * Proctor + Exam 엔티티를 reflection 으로 PK 세팅해서 mock — JPA 가 채워줄 id 를 단위 테스트에서 흉내.
     * ExamServiceTest 의 examWithId / proctorWithId 와 동일 패턴.
     */
    private static Exam examWithProctorId(Integer examId, Integer proctorId) {
        Proctor proctor = Proctor.builder()
                .email("p" + proctorId + "@anvi.io")
                .password("hash")
                .name("이름")
                .phone("01000000000")
                .organization("SSAFY")
                .build();
        setField(proctor, "id", proctorId);

        Exam exam = Exam.builder()
                .proctor(proctor)
                .title("테스트 시험")
                .description("설명")
                .accessUrl("uuid-token")
                .scheduledStart(LocalDateTime.of(2026, 5, 1, 9, 0))
                .scheduledEnd(LocalDateTime.of(2026, 5, 1, 11, 0))
                .maxExaminees((short) 100)
                .build();
        setField(exam, "id", examId);
        return exam;
    }

    private static void setField(Object target, String fieldName, Object value) {
        try {
            Field f = findField(target.getClass(), fieldName);
            f.setAccessible(true);
            f.set(target, value);
        } catch (Exception e) {
            throw new IllegalStateException("Failed to set " + fieldName, e);
        }
    }

    private static Field findField(Class<?> clazz, String name) throws NoSuchFieldException {
        Class<?> c = clazz;
        while (c != null && c != Object.class) {
            try {
                return c.getDeclaredField(name);
            } catch (NoSuchFieldException e) {
                c = c.getSuperclass();
            }
        }
        throw new NoSuchFieldException(name);
    }
}
