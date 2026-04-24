package com.ssafy.anvi.web.domain.auth.service;

import com.ssafy.anvi.web.global.common.redis.RedisKeys;
import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;

/**
 * 사용자별 access token version 관리.
 * 비밀번호 변경/리셋, 로그아웃, 회원 탈퇴 시 INCR하면 해당 사용자의 모든 access token이 즉시 무효화된다.
 *
 * Redis 키 컨벤션: token_version:{proctorId}, TTL 없음(영구). 탈퇴 시 명시적으로 delete.
 */
@Service
@RequiredArgsConstructor
public class TokenVersionService {

    private final RedisTemplate<String, Object> redisTemplate;

    /**
     * 현재 사용자의 token version을 조회. 키 미존재 시 0 반환.
     * 로그인/리프레시 시 발급할 access token의 ver claim 값으로 사용.
     */
    public long get(Integer proctorId) {
        Object stored = redisTemplate.opsForValue().get(RedisKeys.tokenVersion(proctorId));
        if (stored == null) {
            return 0L;
        }
        return Long.parseLong(stored.toString());
    }

    /**
     * version을 1 증가. 기존에 발급된 모든 access token이 무효화됨.
     * Redis INCR은 원자적이므로 동시 호출 안전.
     */
    public long increment(Integer proctorId) {
        Long v = redisTemplate.opsForValue().increment(RedisKeys.tokenVersion(proctorId));
        return v == null ? 0L : v;
    }

    /**
     * 사용자 데이터 정리 (회원 탈퇴 직후).
     * INCR 후 호출해야 잔여 access token이 살아남지 않음.
     */
    public void delete(Integer proctorId) {
        redisTemplate.delete(RedisKeys.tokenVersion(proctorId));
    }
}
