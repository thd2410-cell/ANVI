package com.ssafy.anvi.web.domain.auth.service;

import com.ssafy.anvi.web.domain.auth.dto.AuthRequestDto;
import com.ssafy.anvi.web.domain.auth.dto.AuthResponseDto;
import com.ssafy.anvi.web.domain.proctor.entity.Proctor;
import com.ssafy.anvi.web.domain.proctor.repository.ProctorRepository;
import com.ssafy.anvi.web.global.config.RateLimitProperties;
import com.ssafy.anvi.web.global.exception.BusinessException;
import com.ssafy.anvi.web.global.exception.ErrorCode;
import com.ssafy.anvi.web.global.security.jwt.JwtProvider;
import com.ssafy.anvi.web.global.security.jwt.TokenStatus;
import com.ssafy.anvi.web.global.security.ratelimit.RateLimitService;
import io.jsonwebtoken.Claims;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Locale;

@Slf4j
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class AuthService {

    private static final String ROLE_ADMIN = "ADMIN";
    private static final String ROLE_PROCTOR = "PROCTOR";

    private static final String RATE_LOGIN = "login";
    private static final String RATE_PASSWORD_SEND = "password-send";
    private static final String RATE_PASSWORD_RESET = "password-reset";

    private final ProctorRepository proctorRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtProvider jwtProvider;
    private final RefreshTokenService refreshTokenService;
    private final EmailVerificationService emailVerificationService;
    private final TokenVersionService tokenVersionService;
    private final RateLimitService rateLimitService;
    private final RateLimitProperties rateLimitProperties;

    /**
     * 감독관 회원가입.
     * 이메일 중복을 검증하고 비밀번호를 BCrypt로 해시한 뒤 신규 감독관 계정을 생성한다.
     */
    @Transactional
    public AuthResponseDto.SignUp signUp(AuthRequestDto.SignUp request) {
        String email = normalizeEmail(request.getEmail());
        if (proctorRepository.existsByEmailAndDeletedFalse(email)) {
            throw new BusinessException(ErrorCode.DUPLICATE_EMAIL);
        }

        Proctor proctor = Proctor.builder()
                .email(email)
                .password(passwordEncoder.encode(request.getPassword()))
                .name(request.getName())
                .phone(request.getPhone())
                .organization(request.getOrganization())
                .build();

        Proctor saved = proctorRepository.save(proctor);
        return AuthResponseDto.SignUp.from(saved);
    }

    /**
     * 감독관 로그인.
     * rate limit, 이메일/비밀번호 검증을 통과하면 access token과 refresh token을 발급한다.
     */
    @Transactional
    public LoginResult login(AuthRequestDto.Login request) {
        String email = normalizeEmail(request.getEmail());
        RateLimitProperties.Bucket bucket = rateLimitProperties.login();
        rateLimitService.check(RATE_LOGIN, email, bucket.maxAttempts(), bucket.windowSeconds());

        Proctor proctor = proctorRepository.findByEmailAndDeletedFalse(email)
                .orElseThrow(() -> {
                    log.info("login failure (unknown email) email={}", email);
                    return new BusinessException(ErrorCode.INVALID_CREDENTIALS);
                });

        if (!passwordEncoder.matches(request.getPassword(), proctor.getPassword())) {
            log.info("login failure (bad password) proctorId={}", proctor.getId());
            throw new BusinessException(ErrorCode.INVALID_CREDENTIALS);
        }

        String role = proctor.getAdmin() ? ROLE_ADMIN : ROLE_PROCTOR;
        long version = tokenVersionService.get(proctor.getId());
        String accessToken = jwtProvider.createAccessToken(proctor.getId(), role, version);
        String refreshToken = jwtProvider.createRefreshToken(proctor.getId());

        refreshTokenService.save(proctor.getId(), refreshToken);
        proctor.markLoginAt();
        log.info("login success proctorId={} role={}", proctor.getId(), role);

        return new LoginResult(AuthResponseDto.Login.of(proctor, accessToken), refreshToken);
    }

    /**
     * Logout — 다음을 모두 검증한 뒤에야 세션 무효화를 수행한다.
     *  - 서명/만료/형식 (parse → VALID)
     *  - 토큰 타입 = refresh
     *  - Redis 저장된 현재 사용자 refresh와 정확히 일치 (탈취된 구토큰으로 logout 호출 방지)
     *
     * @param refreshToken HttpOnly 쿠키로 전달된 Refresh Token. null/blank 이면 AUTH-005.
     */
    public void logout(String refreshToken) {
        if (refreshToken == null || refreshToken.isBlank()) {
            throw new BusinessException(ErrorCode.INVALID_REFRESH_TOKEN);
        }

        JwtProvider.ParsedToken parsed = jwtProvider.parseClaims(refreshToken);
        TokenStatus status = parsed.status();
        if (status == TokenStatus.EXPIRED) {
            throw new BusinessException(ErrorCode.TOKEN_EXPIRED);
        }
        if (status == TokenStatus.INVALID) {
            throw new BusinessException(ErrorCode.INVALID_REFRESH_TOKEN);
        }
        Claims claims = parsed.claims();
        if (!JwtProvider.TYPE_REFRESH.equals(jwtProvider.getTokenType(claims))) {
            throw new BusinessException(ErrorCode.INVALID_TOKEN_TYPE);
        }

        Integer proctorId = jwtProvider.getUserId(claims);
        if (!refreshTokenService.matches(proctorId, refreshToken)) {
            // Redis에 없거나 회전된 구 토큰 — 세션 무효화 권한 없음
            throw new BusinessException(ErrorCode.INVALID_REFRESH_TOKEN);
        }

        refreshTokenService.delete(proctorId);
        tokenVersionService.increment(proctorId);
        log.info("logout success proctorId={}", proctorId);
    }

    /**
     * Refresh — 회전 직후 이전 토큰 재사용을 탐지하면 해당 사용자의 모든 세션을 강제 종료한다.
     *
     * @param refreshToken HttpOnly 쿠키로 전달된 Refresh Token. null/blank 이면 AUTH-005.
     */
    public RefreshResult refresh(String refreshToken) {
        if (refreshToken == null || refreshToken.isBlank()) {
            throw new BusinessException(ErrorCode.INVALID_REFRESH_TOKEN);
        }

        JwtProvider.ParsedToken parsed = jwtProvider.parseClaims(refreshToken);
        TokenStatus status = parsed.status();
        if (status == TokenStatus.EXPIRED) {
            throw new BusinessException(ErrorCode.TOKEN_EXPIRED);
        }
        if (status == TokenStatus.INVALID) {
            throw new BusinessException(ErrorCode.INVALID_REFRESH_TOKEN);
        }
        Claims claims = parsed.claims();
        if (!JwtProvider.TYPE_REFRESH.equals(jwtProvider.getTokenType(claims))) {
            throw new BusinessException(ErrorCode.INVALID_TOKEN_TYPE);
        }

        Integer proctorId = jwtProvider.getUserId(claims);

        if (!refreshTokenService.matches(proctorId, refreshToken)) {
            // 토큰 자체는 유효하지만 Redis와 불일치 ->
            // 누군가 회전 후 폐기된 구 토큰으로 시도. 모든 세션 무효화.
            log.warn("refresh REUSE detected proctorId={} — revoking all sessions", proctorId);
            refreshTokenService.delete(proctorId);
            tokenVersionService.increment(proctorId);
            throw new BusinessException(ErrorCode.REFRESH_REUSE_DETECTED);
        }

        Proctor proctor = proctorRepository.findByIdAndDeletedFalse(proctorId)
                .orElseThrow(() -> new BusinessException(ErrorCode.INVALID_REFRESH_TOKEN));

        String role = proctor.getAdmin() ? ROLE_ADMIN : ROLE_PROCTOR;
        long version = tokenVersionService.get(proctor.getId());
        String newAccessToken = jwtProvider.createAccessToken(proctor.getId(), role, version);
        String newRefreshToken = jwtProvider.createRefreshToken(proctor.getId());

        refreshTokenService.save(proctor.getId(), newRefreshToken);

        return new RefreshResult(AuthResponseDto.Token.of(newAccessToken), newRefreshToken);
    }

    /**
     * 로그인 결과 — 응답 body와 쿠키에 내보낼 refresh token을 분리해 반환한다.
     */
    public record LoginResult(AuthResponseDto.Login body, String refreshToken) {}

    /**
     * Refresh 결과 — 응답 body와 새로 발급된 refresh token(쿠키 전송용).
     */
    public record RefreshResult(AuthResponseDto.Token body, String refreshToken) {}

    /**
     * 비밀번호 재설정 코드 발송.
     * 이메일 enumeration 방지를 위해 미등록 이메일도 조용히 성공 반환.
     */
    public void sendPasswordResetCode(AuthRequestDto.SendPasswordCode request) {
        String email = normalizeEmail(request.getEmail());
        RateLimitProperties.Bucket bucket = rateLimitProperties.passwordSend();
        rateLimitService.check(RATE_PASSWORD_SEND, email, bucket.maxAttempts(), bucket.windowSeconds());

        if (!proctorRepository.existsByEmailAndDeletedFalse(email)) {
            return;
        }
        emailVerificationService.sendCode(email, EmailVerificationService.Purpose.PASSWORD_RESET);
    }

    /**
     * 인증 코드 검증 후 새 비밀번호로 변경.
     * 변경 성공 시 기존 모든 세션(refresh token + access token version) 폐기.
     */
    @Transactional
    public void resetPassword(AuthRequestDto.ResetPassword request) {
        String email = normalizeEmail(request.getEmail());
        RateLimitProperties.Bucket bucket = rateLimitProperties.passwordReset();
        rateLimitService.check(RATE_PASSWORD_RESET, email, bucket.maxAttempts(), bucket.windowSeconds());

        if (!request.getNewPassword().equals(request.getNewPasswordConfirm())) {
            throw new BusinessException(ErrorCode.PASSWORD_CONFIRM_MISMATCH);
        }

        emailVerificationService.verifyAndConsume(
                email,
                request.getCode(),
                EmailVerificationService.Purpose.PASSWORD_RESET
        );

        Proctor proctor = proctorRepository.findByEmailAndDeletedFalse(email)
                .orElseThrow(() -> new BusinessException(ErrorCode.VERIFICATION_CODE_INVALID));

        proctor.changePassword(passwordEncoder.encode(request.getNewPassword()));
        refreshTokenService.delete(proctor.getId());
        tokenVersionService.increment(proctor.getId());
        log.info("password reset success proctorId={}", proctor.getId());
    }

    // ==================================================================== helpers

    /**
     * 이메일 정규화.
     * null은 그대로 두고, 값이 있으면 trim + lowercase로 저장/조회 기준을 통일한다.
     */
    private String normalizeEmail(String email) {
        return email == null ? null : email.trim().toLowerCase(Locale.ROOT);
    }
}
