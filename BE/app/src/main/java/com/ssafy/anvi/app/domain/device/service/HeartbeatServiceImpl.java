package com.ssafy.anvi.app.domain.device.service;

import com.ssafy.anvi.app.domain.device.entity.ExamineeDevice;
import com.ssafy.anvi.app.domain.device.repository.ExamineeDeviceRepository;
import com.ssafy.anvi.app.global.exception.BusinessException;
import com.ssafy.anvi.app.global.exception.ErrorCode;
import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.Gauge;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.Timer;
import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.TimeUnit;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class HeartbeatServiceImpl implements HeartbeatService {
    private final ExamineeDeviceRepository deviceRepository;
    private final RedisTemplate<String, Object> redisTemplate;
    private final MeterRegistry meterRegistry;

    private static final long HEARTBEAT_TTL_SECONDS = 60L;

    private Counter receivedCounter;
    private Timer processingTimer;

    /**
     * Heartbeat 운영 모니터링용 metric 등록.
     * - received  : heartbeat 도달 누적
     * - processing: Redis SET + DB UPDATE 한 사이클 latency (p50/p95/p99)
     * - active    : 현재 Redis 에 살아있는 heartbeat 키 수 (= 접속 device 수)
     */
    @PostConstruct
    void registerMetrics() {
        receivedCounter = Counter.builder("anvi.heartbeat.received.total")
                .description("Heartbeat requests received from devices")
                .register(meterRegistry);

        processingTimer = Timer.builder("anvi.heartbeat.processing.time")
                .description("Heartbeat processing (Redis SET + DB UPDATE) time")
                .publishPercentiles(0.5, 0.95, 0.99)
                .register(meterRegistry);

        Gauge.builder("anvi.heartbeat.active.devices", redisTemplate,
                t -> Optional.ofNullable(t.keys("heartbeat:*"))
                        .map(Set::size).orElse(0))
                .description("Active heartbeat keys in Redis (currently connected devices)")
                .register(meterRegistry);
    }

    @Override
    @Transactional
    public void heartbeat(Integer examineeId, Integer deviceId) {
        processingTimer.record(() -> {
            ExamineeDevice device = deviceRepository.findById(deviceId)
                    .orElseThrow(() -> new BusinessException(ErrorCode.DEVICE_NOT_FOUND));

            if(!device.getExaminee().getId().equals(examineeId))
                throw new BusinessException(ErrorCode.AUTH_FORBIDDEN);

            device.updateLastHeartbeat(LocalDateTime.now());

            String key = "heartbeat:" + device.getExaminee().getExamId() + ":" + deviceId;
            redisTemplate.opsForValue().set(key, "1", HEARTBEAT_TTL_SECONDS, TimeUnit.SECONDS);
        });

        receivedCounter.increment();
    }
}
