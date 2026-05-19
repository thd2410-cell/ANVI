package com.ssafy.anvi.app.global.redis;

import com.ssafy.anvi.app.domain.device.entity.ExamineeDeviceStatus;
import com.ssafy.anvi.app.domain.device.repository.ExamineeDeviceStatusRepository;
import com.ssafy.anvi.app.domain.device.type.DeviceStatusCode;
import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.connection.Message;
import org.springframework.data.redis.connection.MessageListener;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.Map;
import java.util.Optional;

@Slf4j
@Component
@RequiredArgsConstructor
public class HeartbeatExpiryListener implements MessageListener {
    private final ExamineeDeviceStatusRepository deviceStatusRepository;
    private final RedisTemplate<String, Object> redisTemplate;
    private final MeterRegistry meterRegistry;

    private Counter expiredCounter;

    @PostConstruct
    void registerMetrics() {
        expiredCounter = Counter.builder("anvi.heartbeat.expired.total")
                .description("Heartbeat TTL expired (device disconnected)")
                .register(meterRegistry);
    }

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

        // 이미 종료상태라면 TTL 만료 감지를 skip => 비정상적 접근에 대한 방어 코드
        Optional<ExamineeDeviceStatus> latestOpt = deviceStatusRepository.findTopByDeviceIdOrderByChangedAtDesc(deviceId);
        if(latestOpt.isPresent()) {
            String currentCode = latestOpt.get().getCode();
            if(DeviceStatusCode.COMPLETED.dbCode().equals(currentCode) || DeviceStatusCode.DISCONNECTED.dbCode().equals(currentCode)) {
                log.info("[Heartbeat] 이미 종료된 기기 입니다. -> 만료 이벤트 무시 deviceId={} currentCode={}", deviceId, currentCode);
                return;
            }
        }

        log.warn("[Heartbeat] TTL 만료 감지 examId={}, deviceId={}", examId, deviceId);

        deviceStatusRepository.save(ExamineeDeviceStatus.of(deviceId, DeviceStatusCode.DISCONNECTED.dbCode()));

        redisTemplate.convertAndSend("EXAMINEE_DISCONNECTED", Map.of(
                "type", "EXAMINEE_DISCONNECTED",
                "examId", examId,
                "deviceId", deviceId
        ));

        expiredCounter.increment();
    }
}
