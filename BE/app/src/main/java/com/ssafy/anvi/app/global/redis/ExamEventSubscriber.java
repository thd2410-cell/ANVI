package com.ssafy.anvi.app.global.redis;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.ssafy.anvi.app.global.sse.SseEmitterRegistry;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.connection.Message;
import org.springframework.data.redis.connection.MessageListener;
import org.springframework.stereotype.Component;

import java.util.Map;

@Slf4j
@Component
@RequiredArgsConstructor
public class ExamEventSubscriber implements MessageListener {
    private final SseEmitterRegistry emitterRegistry;
    private final ObjectMapper objectMapper;

    @Override
    public void onMessage(Message message, byte[] pattern) {
        try {
            Map<String, Object> payload = objectMapper.readValue(message.getBody(), Map.class);
            String type = (String) payload.get("type");
            Integer examId = (Integer) payload.get("examId");

            if(type == null || examId == null) {
                log.warn("[SSE] 잘못된 시험 이벤트 수신 type={}, examId={}", type, examId);
                return;
            }

            log.debug("[SSE] 시험 이벤트 수신 type={}, examId={}", type, examId);
            emitterRegistry.broadcast(examId, type, payload);

        } catch(Exception e) {
            log.error("[SSE] 시험 이벤트 처리 실패", e);
        }
    }
}
