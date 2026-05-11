package com.ssafy.anvi.web.global.redis;

import com.fasterxml.jackson.core.JsonParseException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.redis.connection.Message;

import java.util.HashMap;
import java.util.Map;

import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.mock;

@ExtendWith(MockitoExtension.class)
class RedisMessageSubscriberTest {

    @Mock ObjectMapper objectMapper;

    @InjectMocks RedisMessageSubscriber subscriber;

    @Test
    @DisplayName("유효한 payload 수신 시 예외 없이 처리된다.")
    void onMessage_ValidPayload_NoException() throws Exception {
        // given
        byte[] body = "{\"type\":\"EXAMINEE_CONNECTED\",\"examId\":7}".getBytes();
        Message message = mock(Message.class);
        given(message.getBody()).willReturn(body);
        given(objectMapper.readValue(body, Map.class))
                .willReturn(Map.of("type", "EXAMINEE_CONNECTED", "examId", 7));

        // when & then
        subscriber.onMessage(message, null);
    }

    @Test
    @DisplayName("type 이 없는 payload 는 경고 로그 후 예외 없이 종료된다.")
    void onMessage_MissingType_NoException() throws Exception {
        // given
        byte[] body = "{\"examId\":7}".getBytes();
        Message message = mock(Message.class);
        given(message.getBody()).willReturn(body);
        Map<String, Object> payload = new HashMap<>();
        payload.put("examId", 7);
        given(objectMapper.readValue(body, Map.class)).willReturn(payload);

        // when & then
        subscriber.onMessage(message, null);
    }

    @Test
    @DisplayName("examId 가 없는 payload 는 경고 로그 후 예외 없이 종료된다.")
    void onMessage_MissingExamId_NoException() throws Exception {
        // given
        byte[] body = "{\"type\":\"EXAMINEE_CONNECTED\"}".getBytes();
        Message message = mock(Message.class);
        given(message.getBody()).willReturn(body);
        Map<String, Object> payload = new HashMap<>();
        payload.put("type", "EXAMINEE_CONNECTED");
        given(objectMapper.readValue(body, Map.class)).willReturn(payload);

        // when & then
        subscriber.onMessage(message, null);
    }

    @Test
    @DisplayName("JSON 파싱 실패 시 예외 없이 종료된다.")
    void onMessage_InvalidJson_NoException() throws Exception {
        // given
        byte[] body = "bad-json".getBytes();
        Message message = mock(Message.class);
        given(message.getBody()).willReturn(body);
        given(objectMapper.readValue(body, Map.class))
                .willThrow(new JsonParseException(null, "parse error"));

        // when & then
        subscriber.onMessage(message, null);
    }
}
