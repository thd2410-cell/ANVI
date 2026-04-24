package com.ssafy.anvi.web.global.security.ratelimit;

import com.ssafy.anvi.web.global.common.redis.RedisKeys;
import com.ssafy.anvi.web.global.exception.BusinessException;
import com.ssafy.anvi.web.global.exception.ErrorCode;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;

import java.time.Duration;

/**
 * Redis INCR + EXPIRE 기반 fixed-window rate limiter.
 *
 * <p>알고리즘: 첫 요청 시 카운터를 1로 만들고 TTL을 윈도우 길이로 설정한다.
 * 이후 요청은 INCR로 누적되며 TTL이 갱신되지 않으므로 윈도우 종료 시 자연 소멸한다.
 * 단순/저비용이며 ANVI 트래픽 규모에 적합. (정밀한 sliding window가 필요하면 후속 도입.)
 *
 * <p>한도 초과 시 {@link BusinessException}({@link ErrorCode#RATE_LIMIT_EXCEEDED})를 throw.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class RateLimitService {

    private final RedisTemplate<String, Object> redisTemplate;

    /**
     * @param action        키 네임스페이스 식별자 (예: {@code login})
     * @param subject       제한 단위 (이메일/IP 등). 호출자가 미리 trim/lowercase 정규화할 것.
     * @param maxAttempts   윈도우 내 허용 횟수
     * @param windowSeconds 윈도우 길이(초)
     */
    public void check(String action, String subject, int maxAttempts, int windowSeconds) {
        String key = RedisKeys.rate(action, subject);
        Long count = redisTemplate.opsForValue().increment(key);
        if (count == null) {
            // Redis 응답 누락 시 보수적으로 통과시키되 경고. (가용성 우선)
            log.warn("rate-limit INCR returned null for key={}, allowing request", key);
            return;
        }
        if (count == 1L) {
            // 신규 윈도우 시작 — TTL 부여
            redisTemplate.expire(key, Duration.ofSeconds(windowSeconds));
        }
        if (count > maxAttempts) {
            log.info("rate-limit exceeded action={} subject={} count={} max={}",
                    action, subject, count, maxAttempts);
            throw new BusinessException(ErrorCode.RATE_LIMIT_EXCEEDED);
        }
    }
}
