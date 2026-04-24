package com.ssafy.anvi.web.domain.auth.service;

import com.ssafy.anvi.web.global.common.redis.RedisKeys;
import com.ssafy.anvi.web.global.security.jwt.JwtProperties;
import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;

import java.time.Duration;

@Service
@RequiredArgsConstructor
public class RefreshTokenService {

    private final RedisTemplate<String, Object> redisTemplate;
    private final JwtProperties jwtProperties;

    public void save(Integer proctorId, String refreshToken) {
        redisTemplate.opsForValue().set(
                RedisKeys.refresh(proctorId),
                refreshToken,
                Duration.ofMillis(jwtProperties.refreshTokenExpiration())
        );
    }

    public boolean matches(Integer proctorId, String refreshToken) {
        Object stored = redisTemplate.opsForValue().get(RedisKeys.refresh(proctorId));
        return stored != null && stored.equals(refreshToken);
    }

    public void delete(Integer proctorId) {
        redisTemplate.delete(RedisKeys.refresh(proctorId));
    }
}
