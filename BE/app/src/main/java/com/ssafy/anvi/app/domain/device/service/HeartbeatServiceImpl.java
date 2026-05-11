package com.ssafy.anvi.app.domain.device.service;

import com.ssafy.anvi.app.domain.device.entity.ExamineeDevice;
import com.ssafy.anvi.app.domain.device.repository.ExamineeDeviceRepository;
import com.ssafy.anvi.app.global.exception.BusinessException;
import com.ssafy.anvi.app.global.exception.ErrorCode;
import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.concurrent.TimeUnit;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class HeartbeatServiceImpl implements HeartbeatService {
    private final ExamineeDeviceRepository deviceRepository;
    private final RedisTemplate<String, Object> redisTemplate;

    private static final long HEARTBEAT_TTL_SECONDS = 60L;

    @Override
    @Transactional
    public void heartbeat(Integer examineeId, Integer deviceId) {
        ExamineeDevice device = deviceRepository.findById(deviceId)
                .orElseThrow(() -> new BusinessException(ErrorCode.DEVICE_NOT_FOUND));

        if(!device.getExaminee().getId().equals(examineeId))
            throw new BusinessException(ErrorCode.AUTH_FORBIDDEN);

        device.updateLastHeartbeat(LocalDateTime.now());

        String key = "heartbeat:" + device.getExaminee().getExamId() + ":" + deviceId;
        redisTemplate.opsForValue().set(key, "1", HEARTBEAT_TTL_SECONDS, TimeUnit.SECONDS);
    }
}
