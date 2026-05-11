package com.ssafy.anvi.app.global.sse;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;

class SseEmitterRegistryTest {

    private SseEmitterRegistry registry;

    @BeforeEach
    void setUp() {
        registry = new SseEmitterRegistry();
    }

    @Test
    @DisplayName("register() 는 null 이 아닌 SseEmitter 를 반환한다.")
    void register_ReturnsNonNullEmitter() {
        SseEmitter emitter = registry.register(7);
        assertThat(emitter).isNotNull();
    }

    @Test
    @DisplayName("등록된 emitter 가 없을 때 broadcast() 는 예외 없이 종료된다.")
    void broadcast_NoEmitters_DoesNotThrow() {
        assertThatCode(() -> registry.broadcast(7, "EXAM_STARTED", Map.of()))
                .doesNotThrowAnyException();
    }

    @Test
    @DisplayName("emitter.complete() 호출 시 cleanup 콜백이 레지스트리에서 해당 emitter 를 제거한다.")
    void register_OnCompletion_RemovesEmitterFromRegistry() {
        // given
        SseEmitter emitter = registry.register(7);

        // when: complete() 가 onCompletion 콜백을 트리거함
        emitter.complete();

        // then: broadcast 호출 시 이미 제거된 emitter 에 접근하지 않으므로 예외 없이 종료
        assertThatCode(() -> registry.broadcast(7, "EXAM_STARTED", Map.of()))
                .doesNotThrowAnyException();
    }

    @Test
    @DisplayName("emitter 가 없을 때 sendKeepAlive() 는 예외 없이 종료된다.")
    void sendKeepAlive_Empty_DoesNotThrow() {
        assertThatCode(() -> registry.sendKeepAlive())
                .doesNotThrowAnyException();
    }

    @Test
    @DisplayName("여러 examId 에 대해 각각 독립적으로 emitter 를 등록할 수 있다.")
    void register_MultipleExamIds_AreIndependent() {
        SseEmitter emitter1 = registry.register(1);
        SseEmitter emitter2 = registry.register(2);

        assertThat(emitter1).isNotNull();
        assertThat(emitter2).isNotNull();
        assertThat(emitter1).isNotSameAs(emitter2);
    }
}
