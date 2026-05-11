package com.ssafy.anvi.web.global.redis;

import com.fasterxml.jackson.databind.ObjectMapper;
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
    private final ObjectMapper objectMapper;

    @Override
    public void onMessage(Message message, byte[] pattern) {
        try {
            Map<String, Object> payload = objectMapper.readValue(message.getBody(), Map.class);
            String type = (String) payload.get("type");
            Integer examId = (Integer) payload.get("examId");

            if(type == null || examId == null) {
                log.warn("[Redis] 필수 필드 누락 payload={}", payload);
                return;
            }

            // todo: SSE 작업 완료 후 아래 log를 registry.broadcast(examId, type, payload)로 교체할 것.
            // 현재는 테스트 용으로 로그만 출력 중
            log.info("[Redis] 이벤트 수신 type={}, examId={}, payload={}", type, examId, payload);
        } catch(Exception e) {
            log.error("[Redis] 메세지 처리 실패 message={}", new String(message.getBody()), e);
        }
    }
}
