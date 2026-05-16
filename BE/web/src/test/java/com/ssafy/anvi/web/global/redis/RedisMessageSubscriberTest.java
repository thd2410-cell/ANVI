package com.ssafy.anvi.web.global.redis;

import com.fasterxml.jackson.core.JsonParseException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.ssafy.anvi.web.global.sse.SseEmitterRegistry;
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
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;

@ExtendWith(MockitoExtension.class)
class RedisMessageSubscriberTest {

    @Mock ObjectMapper objectMapper;
    @Mock SseEmitterRegistry emitterRegistry;

    @InjectMocks RedisMessageSubscriber subscriber;

    @Test
    @DisplayName("유효한 payload 수신 시 emitterRegistry.broadcast 가 1회 호출된다.")
    void onMessage_ValidPayload_BroadcastsToRegistry() throws Exception {
        // given
        byte[] body = "{\"type\":\"EXAMINEE_CONNECTED\",\"examId\":7}".getBytes();
        Message message = mock(Message.class);
        given(message.getBody()).willReturn(body);
        Map<String, Object> payload = Map.of("type", "EXAMINEE_CONNECTED", "examId", 7);
        given(objectMapper.readValue(body, Map.class)).willReturn(payload);

        // when
        subscriber.onMessage(message, null);

        // then
        verify(emitterRegistry, times(1)).broadcast(7, "EXAMINEE_CONNECTED", payload);
    }

    @Test
    @DisplayName("시험 상태 이벤트 payload 수신 시 동일 type 으로 broadcast 한다.")
    void onMessage_ExamStatusPayload_BroadcastsToRegistry() throws Exception {
        // given
        byte[] body = "{\"type\":\"EXAM_STARTED\",\"examId\":7}".getBytes();
        Message message = mock(Message.class);
        given(message.getBody()).willReturn(body);
        Map<String, Object> payload = Map.of("type", "EXAM_STARTED", "examId", 7);
        given(objectMapper.readValue(body, Map.class)).willReturn(payload);

        // when
        subscriber.onMessage(message, null);

        // then
        verify(emitterRegistry, times(1)).broadcast(7, "EXAM_STARTED", payload);
    }

    @Test
    @DisplayName("type 이 없는 payload 는 경고 로그 후 broadcast 미호출.")
    void onMessage_MissingType_DoesNotBroadcast() throws Exception {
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
    @DisplayName("examId 가 없는 payload 는 경고 로그 후 broadcast 미호출.")
    void onMessage_MissingExamId_DoesNotBroadcast() throws Exception {
        // given
        byte[] body = "{\"type\":\"EXAMINEE_CONNECTED\"}".getBytes();
        Message message = mock(Message.class);
        given(message.getBody()).willReturn(body);
        Map<String, Object> payload = new HashMap<>();
        payload.put("type", "EXAMINEE_CONNECTED");
        given(objectMapper.readValue(body, Map.class)).willReturn(payload);

        // when
        subscriber.onMessage(message, null);

        // then
        verify(emitterRegistry, never()).broadcast(any(), any(), any());
    }

    @Test
    @DisplayName("examId 가 Long 으로 들어와도 Integer 로 안전 변환되어 broadcast 호출된다.")
    void onMessage_LongExamId_BroadcastsAsInteger() throws Exception {
        // given — Redis serializer/발행 주체에 따라 examId 가 Long 으로 들어올 수 있다.
        byte[] body = "{\"type\":\"EXAMINEE_CONNECTED\",\"examId\":7}".getBytes();
        Message message = mock(Message.class);
        given(message.getBody()).willReturn(body);
        Map<String, Object> payload = Map.of("type", "EXAMINEE_CONNECTED", "examId", 7L);  // ← Long
        given(objectMapper.readValue(body, Map.class)).willReturn(payload);

        // when
        subscriber.onMessage(message, null);

        // then — 직접 (Integer) 캐스팅이었으면 ClassCastException 으로 catch 에 떨어져 broadcast 0회였을 것
        verify(emitterRegistry, times(1)).broadcast(7, "EXAMINEE_CONNECTED", payload);
    }

    @Test
    @DisplayName("JSON 파싱 실패 시 예외 없이 종료 + broadcast 미호출.")
    void onMessage_InvalidJson_DoesNotBroadcast() throws Exception {
        // given
        byte[] body = "bad-json".getBytes();
        Message message = mock(Message.class);
        given(message.getBody()).willReturn(body);
        given(objectMapper.readValue(body, Map.class))
                .willThrow(new JsonParseException(null, "parse error"));

        // when
        subscriber.onMessage(message, null);

        // then
        verify(emitterRegistry, never()).broadcast(any(), any(), any());
    }
}
