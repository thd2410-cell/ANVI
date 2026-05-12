package com.ssafy.anvi.web.global.redis;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.ssafy.anvi.web.global.sse.SseEmitterRegistry;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.connection.Message;
import org.springframework.data.redis.connection.MessageListener;
import org.springframework.stereotype.Component;

import java.util.Map;

@Slf4j
@Component
@RequiredArgsConstructor
public class RedisMessageSubscriber implements MessageListener {

    private final SseEmitterRegistry emitterRegistry;
    private final ObjectMapper objectMapper;

    @Override
    public void onMessage(Message message, byte[] pattern) {
        try {
            Map<String, Object> payload = objectMapper.readValue(message.getBody(), Map.class);
            String type = (String) payload.get("type");
            Object examIdRaw = payload.get("examId");
            Integer examId = (examIdRaw instanceof Number n) ? n.intValue() : null;

            if (type == null || examId == null) {
                log.warn("[Redis] 필수 필드 누락 payload={}", payload);
                return;
            }

            log.debug("[Redis] 이벤트 수신 type={} examId={}", type, examId);
            emitterRegistry.broadcast(examId, type, payload);
        } catch (Exception e) {
            log.error("[Redis] 메세지 처리 실패 message={}", new String(message.getBody()), e);
        }
    }
}
