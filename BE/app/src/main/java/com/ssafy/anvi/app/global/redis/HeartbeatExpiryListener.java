package com.ssafy.anvi.app.global.redis;

import com.ssafy.anvi.app.domain.device.entity.ExamineeDeviceStatus;
import com.ssafy.anvi.app.domain.device.repository.ExamineeDeviceStatusRepository;
import com.ssafy.anvi.app.domain.device.type.DeviceStatusCode;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.connection.Message;
import org.springframework.data.redis.connection.MessageListener;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.Map;

@Slf4j
@Component
@RequiredArgsConstructor
public class HeartbeatExpiryListener implements MessageListener {
    private final ExamineeDeviceStatusRepository deviceStatusRepository;
    private final RedisTemplate<String, Object> redisTemplate;

    @Override
    @Transactional
    public void onMessage(Message message, byte[] pattern) {
        String key = new String(message.getBody());

        if(!key.startsWith("heartbeat:")) return;

        String[] parts = key.split(":");
        if(parts.length != 3) {
            log.warn("[Heartbeat] 잘못된 키 형식의 입력이 있습니다. key={}", key);
            return;
        }

        Integer examId   = Integer.parseInt(parts[1]);
        Integer deviceId = Integer.parseInt(parts[2]);

        log.warn("[Heartbeat] TTL 만료 감지 examId={}, deviceId={}", examId, deviceId);

        deviceStatusRepository.save(ExamineeDeviceStatus.of(deviceId, DeviceStatusCode.DISCONNECTED.dbCode()));

        redisTemplate.convertAndSend("EXAMINEE_DISCONNECTED", Map.of(
                "type", "EXAMINEE_DISCONNECTED",
                "examId", examId,
                "deviceId", deviceId
        ));
    }
}
