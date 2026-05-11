package com.ssafy.anvi.app.global.redis;

import com.fasterxml.jackson.core.JsonParseException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.ssafy.anvi.app.global.sse.SseEmitterRegistry;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.redis.connection.Message;

import java.util.HashMap;
import java.util.Map;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

@ExtendWith(MockitoExtension.class)
class ExamEventSubscriberTest {

    @Mock SseEmitterRegistry emitterRegistry;
    @Mock ObjectMapper objectMapper;

    @InjectMocks ExamEventSubscriber subscriber;

    @Test
    @DisplayName("유효한 payload 수신 시 emitterRegistry.broadcast()가 examId와 type으로 호출된다.")
    void onMessage_ValidPayload_CallsBroadcastWithCorrectArgs() throws Exception {
        // given
        byte[] body = "{\"type\":\"EXAM_STARTED\",\"examId\":7}".getBytes();
        Message message = mock(Message.class);
        given(message.getBody()).willReturn(body);
        given(objectMapper.readValue(body, Map.class))
                .willReturn(Map.of("type", "EXAM_STARTED", "examId", 7));

        // when
        subscriber.onMessage(message, null);

        // then
        verify(emitterRegistry).broadcast(eq(7), eq("EXAM_STARTED"), any());
    }

    @Test
    @DisplayName("type 필드가 없는 payload는 broadcast 없이 무시된다.")
    void onMessage_MissingType_NoBroadcast() throws Exception {
        // given
        byte[] body = "{\"examId\":7}".getBytes();
        Message message = mock(Message.class);
        given(message.getBody()).willReturn(body);
        Map<String, Object> payload = new HashMap<>();
        payload.put("examId", 7);
        given(objectMapper.readValue(body, Map.class)).willReturn(payload);

        // when
        subscriber.onMessage(message, null);

        // then
        verify(emitterRegistry, never()).broadcast(any(), any(), any());
    }

    @Test
    @DisplayName("examId 필드가 없는 payload는 broadcast 없이 무시된다.")
    void onMessage_MissingExamId_NoBroadcast() throws Exception {
        // given
        byte[] body = "{\"type\":\"EXAM_STARTED\"}".getBytes();
        Message message = mock(Message.class);
        given(message.getBody()).willReturn(body);
        Map<String, Object> payload = new HashMap<>();
        payload.put("type", "EXAM_STARTED");
        given(objectMapper.readValue(body, Map.class)).willReturn(payload);

        // when
        subscriber.onMessage(message, null);

        // then
        verify(emitterRegistry, never()).broadcast(any(), any(), any());
    }

    @Test
    @DisplayName("JSON 파싱 실패 시 예외 없이 종료된다.")
    void onMessage_InvalidJson_NoExceptionThrown() throws Exception {
        // given
        byte[] body = "not-json".getBytes();
        Message message = mock(Message.class);
        given(message.getBody()).willReturn(body);
        given(objectMapper.readValue(body, Map.class))
                .willThrow(new JsonParseException(null, "parse error"));

        // when & then: 예외 없이 정상 종료되어야 함
        subscriber.onMessage(message, null);
        verify(emitterRegistry, never()).broadcast(any(), any(), any());
    }
}
