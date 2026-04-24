package com.ssafy.anvi.web.domain.auth.service;

import com.ssafy.anvi.web.global.common.redis.RedisKeys;
import com.ssafy.anvi.web.global.config.VerificationProperties;
import com.ssafy.anvi.web.global.exception.BusinessException;
import com.ssafy.anvi.web.global.exception.ErrorCode;
import com.ssafy.anvi.web.global.mail.MailService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Duration;
import java.util.HexFormat;
import java.util.Locale;

@Service
@RequiredArgsConstructor
public class EmailVerificationService {

    public enum Purpose { PASSWORD_RESET, WITHDRAWAL }

    private final RedisTemplate<String, Object> redisTemplate;
    private final MailService mailService;
    private final VerificationProperties props;
    private final SecureRandom random = new SecureRandom();

    /** 쿨다운 체크 -> 코드 생성 -> Redis에는 해시 저장 -> 평문 코드만 메일로 발송 */
    public void sendCode(String email, Purpose purpose) {
        String normalized = normalize(email);
        String cooldownKey = RedisKeys.verifyCooldown(purposeToken(purpose), normalized);
        Boolean set = redisTemplate.opsForValue()
                .setIfAbsent(cooldownKey, "1", Duration.ofSeconds(props.cooldownSeconds()));
        if (Boolean.FALSE.equals(set)) {
            throw new BusinessException(ErrorCode.VERIFICATION_COOLDOWN);
        }
        String code = generateCode(props.codeLength());
        redisTemplate.opsForValue().set(
                RedisKeys.verifyCode(purposeToken(purpose), normalized),
                hash(code),
                Duration.ofSeconds(props.codeTtlSeconds())
        );
        mailService.sendVerificationCode(normalized, code, props.codeTtlSeconds());
    }

    /**
     * 코드 검증 + 성공 시 Redis에서 삭제 (one-shot).
     * 비교는 constant-time(MessageDigest.isEqual)으로 timing attack을 방지한다.
     */
    public void verifyAndConsume(String email, String code, Purpose purpose) {
        String normalized = normalize(email);
        String key = RedisKeys.verifyCode(purposeToken(purpose), normalized);
        Object stored = redisTemplate.opsForValue().get(key);
        if (stored == null) {
            throw new BusinessException(ErrorCode.VERIFICATION_CODE_INVALID);
        }
        byte[] storedBytes = stored.toString().getBytes(StandardCharsets.UTF_8);
        byte[] candidateBytes = hash(code).getBytes(StandardCharsets.UTF_8);
        if (!MessageDigest.isEqual(storedBytes, candidateBytes)) {
            throw new BusinessException(ErrorCode.VERIFICATION_CODE_INVALID);
        }
        redisTemplate.delete(key);
    }

    private String generateCode(int length) {
        StringBuilder sb = new StringBuilder(length);
        for (int i = 0; i < length; i++) {
            sb.append(random.nextInt(10));
        }
        return sb.toString();
    }

    private String hash(String code) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] digest = md.digest(code.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest);
        } catch (NoSuchAlgorithmException e) {
            // SHA-256은 JDK 표준 — 도달 불가
            throw new IllegalStateException("SHA-256 not available", e);
        }
    }

    private String normalize(String email) {
        return email == null ? null : email.trim().toLowerCase(Locale.ROOT);
    }

    private String purposeToken(Purpose p) {
        return p.name().toLowerCase(Locale.ROOT);
    }
}
