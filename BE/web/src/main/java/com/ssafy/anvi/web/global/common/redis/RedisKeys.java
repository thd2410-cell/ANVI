package com.ssafy.anvi.web.global.common.redis;

/**
 * Redis 키 컨벤션 상수.
 *
 * 모든 Redis 키 prefix를 한 곳에서 관리하여 충돌/오타를 방지하고,
 * 운영 환경에서 키 패턴을 빠르게 식별할 수 있도록 한다.
 *
 * 네임스페이스 규칙: <domain>:<purpose>:<id...>
 *
 *   refresh:{proctorId} — 사용자별 단일 refresh token (rotation 시 덮어씀)
 *   token_version:{proctorId} — 사용자별 access token version 카운터 (TTL 없음)
 *   verify:code:{purpose}:{email} — 이메일 인증 코드 해시
 *   verify:cooldown:{purpose}:{email} — 이메일 코드 발송 쿨다운 마커
 *   rate:{action}:{key} — sliding window 카운터 (TTL=window)
 */
public final class RedisKeys {

    private RedisKeys() {
        throw new AssertionError("Utility class");
    }

    // === Auth: Refresh / Token Version ===
    private static final String REFRESH_PREFIX = "refresh:";
    private static final String TOKEN_VERSION_PREFIX = "token_version:";

    public static String refresh(Integer proctorId) {
        return REFRESH_PREFIX + proctorId;
    }

    public static String tokenVersion(Integer proctorId) {
        return TOKEN_VERSION_PREFIX + proctorId;
    }

    // === Auth: Email Verification ===
    private static final String VERIFY_CODE_FMT = "verify:code:%s:%s";
    private static final String VERIFY_COOLDOWN_FMT = "verify:cooldown:%s:%s";

    public static String verifyCode(String purpose, String email) {
        return VERIFY_CODE_FMT.formatted(purpose, email);
    }

    public static String verifyCooldown(String purpose, String email) {
        return VERIFY_COOLDOWN_FMT.formatted(purpose, email);
    }

    // === Rate Limit ===
    private static final String RATE_FMT = "rate:%s:%s";

    /**
     * @param action 액션 식별자 (예: {@code login}, {@code password-send}, {@code password-reset})
     * @param key    제한 단위 (예: 이메일, IP)
     */
    public static String rate(String action, String key) {
        return RATE_FMT.formatted(action, key);
    }
}
