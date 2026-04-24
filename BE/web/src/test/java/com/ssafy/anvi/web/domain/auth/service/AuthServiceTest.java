package com.ssafy.anvi.web.domain.auth.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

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
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.util.ReflectionTestUtils;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    @Mock
    private ProctorRepository proctorRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private JwtProvider jwtProvider;

    @Mock
    private RefreshTokenService refreshTokenService;

    @Mock
    private EmailVerificationService emailVerificationService;

    @Mock
    private TokenVersionService tokenVersionService;

    @Mock
    private RateLimitService rateLimitService;

    private AuthService authService;

    @BeforeEach
    void setUp() {
        RateLimitProperties properties = new RateLimitProperties(
                new RateLimitProperties.Bucket(10, 60),
                new RateLimitProperties.Bucket(3, 60),
                new RateLimitProperties.Bucket(5, 60)
        );

        authService = new AuthService(
                proctorRepository,
                passwordEncoder,
                jwtProvider,
                refreshTokenService,
                emailVerificationService,
                tokenVersionService,
                rateLimitService,
                properties
        );
    }

    @Test
    @DisplayName("회원가입 시 이메일이 이미 존재하면 DUPLICATE_EMAIL 예외를 던진다.")
    void signUp_DuplicateEmail() {
        AuthRequestDto.SignUp request = signUpRequest("  Admin@Anvi.io ", "Admin1234!@", "홍길동");
        when(proctorRepository.existsByEmailAndDeletedFalse("admin@anvi.io")).thenReturn(true);

        assertThatThrownBy(() -> authService.signUp(request))
                .isInstanceOf(BusinessException.class)
                .extracting("errorCode")
                .isEqualTo(ErrorCode.DUPLICATE_EMAIL);

        verify(proctorRepository, never()).save(any());
    }

    @Test
    @DisplayName("회원가입 성공 시 이메일을 normalize하고 암호화 비밀번호로 저장한다.")
    void signUp_Success() {
        AuthRequestDto.SignUp request = signUpRequest("  Admin@Anvi.io ", "Admin1234!@", "홍길동");
        when(proctorRepository.existsByEmailAndDeletedFalse("admin@anvi.io")).thenReturn(false);
        when(passwordEncoder.encode("Admin1234!@")).thenReturn("encoded-password");
        when(proctorRepository.save(any(Proctor.class))).thenAnswer(invocation -> {
            Proctor proctor = invocation.getArgument(0);
            ReflectionTestUtils.setField(proctor, "id", 1);
            return proctor;
        });

        AuthResponseDto.SignUp result = authService.signUp(request);

        assertThat(result.getProctorId()).isEqualTo(1);
        assertThat(result.getEmail()).isEqualTo("admin@anvi.io");
        assertThat(result.getName()).isEqualTo("홍길동");
    }

    @Test
    @DisplayName("로그인 시 존재하지 않는 이메일이면 INVALID_CREDENTIALS 예외를 던진다.")
    void login_UnknownEmail() {
        AuthRequestDto.Login request = loginRequest("NoUser@anvi.io", "Admin1234!@");
        when(proctorRepository.findByEmailAndDeletedFalse("nouser@anvi.io")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> authService.login(request))
                .isInstanceOf(BusinessException.class)
                .extracting("errorCode")
                .isEqualTo(ErrorCode.INVALID_CREDENTIALS);

        verify(rateLimitService).check(eq("login"), eq("nouser@anvi.io"), eq(10), eq(60));
    }

    @Test
    @DisplayName("로그인 시 비밀번호가 다르면 INVALID_CREDENTIALS 예외를 던진다.")
    void login_BadPassword() {
        AuthRequestDto.Login request = loginRequest("admin@anvi.io", "Wrong1234!@");
        Proctor proctor = proctor(1, "admin@anvi.io", "encoded", false);
        when(proctorRepository.findByEmailAndDeletedFalse("admin@anvi.io")).thenReturn(Optional.of(proctor));
        when(passwordEncoder.matches("Wrong1234!@", "encoded")).thenReturn(false);

        assertThatThrownBy(() -> authService.login(request))
                .isInstanceOf(BusinessException.class)
                .extracting("errorCode")
                .isEqualTo(ErrorCode.INVALID_CREDENTIALS);
    }

    @Test
    @DisplayName("로그인 성공 시 access/refresh 토큰을 발급하고 refresh token을 저장한다.")
    void login_Success() {
        AuthRequestDto.Login request = loginRequest("admin@anvi.io", "Admin1234!@");
        Proctor proctor = proctor(1, "admin@anvi.io", "encoded", false);
        when(proctorRepository.findByEmailAndDeletedFalse("admin@anvi.io")).thenReturn(Optional.of(proctor));
        when(passwordEncoder.matches("Admin1234!@", "encoded")).thenReturn(true);
        when(tokenVersionService.get(1)).thenReturn(2L);
        when(jwtProvider.createAccessToken(1, "PROCTOR", 2L)).thenReturn("access-token");
        when(jwtProvider.createRefreshToken(1)).thenReturn("refresh-token");

        AuthService.LoginResult result = authService.login(request);

        assertThat(result.body().getAccessToken()).isEqualTo("access-token");
        assertThat(result.refreshToken()).isEqualTo("refresh-token");
        assertThat(proctor.getLastLoginAt()).isNotNull();
        verify(refreshTokenService).save(1, "refresh-token");
    }

    @Test
    @DisplayName("로그아웃 시 쿠키에 refresh 값이 없으면 INVALID_REFRESH_TOKEN 예외를 던진다.")
    void logout_NullToken() {
        assertThatThrownBy(() -> authService.logout(null))
                .isInstanceOf(BusinessException.class)
                .extracting("errorCode")
                .isEqualTo(ErrorCode.INVALID_REFRESH_TOKEN);
    }

    @Test
    @DisplayName("로그아웃 시 refresh 값이 공백이면 INVALID_REFRESH_TOKEN 예외를 던진다.")
    void logout_BlankToken() {
        assertThatThrownBy(() -> authService.logout("   "))
                .isInstanceOf(BusinessException.class)
                .extracting("errorCode")
                .isEqualTo(ErrorCode.INVALID_REFRESH_TOKEN);
    }

    @Test
    @DisplayName("로그아웃 시 만료된 refresh token이면 TOKEN_EXPIRED 예외를 던진다.")
    void logout_ExpiredToken() {
        when(jwtProvider.parseClaims("refresh-token"))
                .thenReturn(new JwtProvider.ParsedToken(TokenStatus.EXPIRED, null));

        assertThatThrownBy(() -> authService.logout("refresh-token"))
                .isInstanceOf(BusinessException.class)
                .extracting("errorCode")
                .isEqualTo(ErrorCode.TOKEN_EXPIRED);
    }

    @Test
    @DisplayName("로그아웃 시 refresh 타입이 아니면 INVALID_TOKEN_TYPE 예외를 던진다.")
    void logout_InvalidTokenType() {
        Claims claims = org.mockito.Mockito.mock(Claims.class);
        when(jwtProvider.parseClaims("refresh-token"))
                .thenReturn(new JwtProvider.ParsedToken(TokenStatus.VALID, claims));
        when(jwtProvider.getTokenType(claims)).thenReturn(JwtProvider.TYPE_ACCESS);

        assertThatThrownBy(() -> authService.logout("refresh-token"))
                .isInstanceOf(BusinessException.class)
                .extracting("errorCode")
                .isEqualTo(ErrorCode.INVALID_TOKEN_TYPE);
    }

    @Test
    @DisplayName("로그아웃 성공 시 refresh token 삭제와 token version 증가를 수행한다.")
    void logout_Success() {
        Claims claims = org.mockito.Mockito.mock(Claims.class);
        when(jwtProvider.parseClaims("refresh-token"))
                .thenReturn(new JwtProvider.ParsedToken(TokenStatus.VALID, claims));
        when(jwtProvider.getTokenType(claims)).thenReturn(JwtProvider.TYPE_REFRESH);
        when(jwtProvider.getUserId(claims)).thenReturn(1);
        when(refreshTokenService.matches(1, "refresh-token")).thenReturn(true);

        authService.logout("refresh-token");

        verify(refreshTokenService).delete(1);
        verify(tokenVersionService).increment(1);
    }

    @Test
    @DisplayName("토큰 재발급 시 쿠키 값이 null/blank이면 INVALID_REFRESH_TOKEN 예외를 던진다.")
    void refresh_NullOrBlankToken() {
        assertThatThrownBy(() -> authService.refresh(null))
                .isInstanceOf(BusinessException.class)
                .extracting("errorCode")
                .isEqualTo(ErrorCode.INVALID_REFRESH_TOKEN);

        assertThatThrownBy(() -> authService.refresh(""))
                .isInstanceOf(BusinessException.class)
                .extracting("errorCode")
                .isEqualTo(ErrorCode.INVALID_REFRESH_TOKEN);
    }

    @Test
    @DisplayName("토큰 재발급 시 refresh 재사용이 감지되면 모든 세션을 폐기하고 예외를 던진다.")
    void refresh_ReuseDetected() {
        Claims claims = org.mockito.Mockito.mock(Claims.class);
        when(jwtProvider.parseClaims("refresh-token"))
                .thenReturn(new JwtProvider.ParsedToken(TokenStatus.VALID, claims));
        when(jwtProvider.getTokenType(claims)).thenReturn(JwtProvider.TYPE_REFRESH);
        when(jwtProvider.getUserId(claims)).thenReturn(1);
        when(refreshTokenService.matches(1, "refresh-token")).thenReturn(false);

        assertThatThrownBy(() -> authService.refresh("refresh-token"))
                .isInstanceOf(BusinessException.class)
                .extracting("errorCode")
                .isEqualTo(ErrorCode.REFRESH_REUSE_DETECTED);

        verify(refreshTokenService).delete(1);
        verify(tokenVersionService).increment(1);
    }

    @Test
    @DisplayName("토큰 재발급 성공 시 새 access/refresh token을 발급하고 refresh를 회전한다.")
    void refresh_Success() {
        Claims claims = org.mockito.Mockito.mock(Claims.class);
        Proctor proctor = proctor(1, "admin@anvi.io", "encoded", true);

        when(jwtProvider.parseClaims("refresh-token"))
                .thenReturn(new JwtProvider.ParsedToken(TokenStatus.VALID, claims));
        when(jwtProvider.getTokenType(claims)).thenReturn(JwtProvider.TYPE_REFRESH);
        when(jwtProvider.getUserId(claims)).thenReturn(1);
        when(refreshTokenService.matches(1, "refresh-token")).thenReturn(true);
        when(proctorRepository.findByIdAndDeletedFalse(1)).thenReturn(Optional.of(proctor));
        when(tokenVersionService.get(1)).thenReturn(5L);
        when(jwtProvider.createAccessToken(1, "ADMIN", 5L)).thenReturn("new-access");
        when(jwtProvider.createRefreshToken(1)).thenReturn("new-refresh");

        AuthService.RefreshResult result = authService.refresh("refresh-token");

        assertThat(result.body().getAccessToken()).isEqualTo("new-access");
        assertThat(result.refreshToken()).isEqualTo("new-refresh");
        verify(refreshTokenService).save(1, "new-refresh");
    }

    @Test
    @DisplayName("비밀번호 재설정 코드 발송 시 미등록 이메일은 조용히 성공 처리한다.")
    void sendPasswordResetCode_UnknownEmail() {
        AuthRequestDto.SendPasswordCode request = sendPasswordCodeRequest("NoUser@anvi.io");
        when(proctorRepository.existsByEmailAndDeletedFalse("nouser@anvi.io")).thenReturn(false);

        authService.sendPasswordResetCode(request);

        verify(rateLimitService).check(eq("password-send"), eq("nouser@anvi.io"), eq(3), eq(60));
        verify(emailVerificationService, never()).sendCode(any(), any());
    }

    @Test
    @DisplayName("비밀번호 재설정 코드 발송 시 등록된 이메일이면 인증코드를 발송한다.")
    void sendPasswordResetCode_KnownEmail() {
        AuthRequestDto.SendPasswordCode request = sendPasswordCodeRequest("Admin@anvi.io");
        when(proctorRepository.existsByEmailAndDeletedFalse("admin@anvi.io")).thenReturn(true);

        authService.sendPasswordResetCode(request);

        verify(emailVerificationService).sendCode("admin@anvi.io", EmailVerificationService.Purpose.PASSWORD_RESET);
    }

    @Test
    @DisplayName("비밀번호 재설정 시 확인 비밀번호가 다르면 PASSWORD_CONFIRM_MISMATCH 예외를 던진다.")
    void resetPassword_ConfirmMismatch() {
        AuthRequestDto.ResetPassword request = resetPasswordRequest(
                "admin@anvi.io", "123456", "NewPass1234!@", "Mismatch1234!@"
        );

        assertThatThrownBy(() -> authService.resetPassword(request))
                .isInstanceOf(BusinessException.class)
                .extracting("errorCode")
                .isEqualTo(ErrorCode.PASSWORD_CONFIRM_MISMATCH);

        verify(emailVerificationService, never()).verifyAndConsume(any(), any(), any());
    }

    @Test
    @DisplayName("비밀번호 재설정 성공 시 비밀번호 변경 후 모든 세션을 폐기한다.")
    void resetPassword_Success() {
        AuthRequestDto.ResetPassword request = resetPasswordRequest(
                "Admin@anvi.io", "123456", "NewPass1234!@", "NewPass1234!@"
        );
        Proctor proctor = proctor(3, "admin@anvi.io", "old-encoded", false);

        when(proctorRepository.findByEmailAndDeletedFalse("admin@anvi.io")).thenReturn(Optional.of(proctor));
        when(passwordEncoder.encode("NewPass1234!@")).thenReturn("new-encoded");

        authService.resetPassword(request);

        verify(emailVerificationService)
                .verifyAndConsume("admin@anvi.io", "123456", EmailVerificationService.Purpose.PASSWORD_RESET);
        verify(refreshTokenService).delete(3);
        verify(tokenVersionService).increment(3);
        assertThat(proctor.getPassword()).isEqualTo("new-encoded");
    }

    private AuthRequestDto.SignUp signUpRequest(String email, String password, String name) {
        AuthRequestDto.SignUp request = new AuthRequestDto.SignUp();
        ReflectionTestUtils.setField(request, "email", email);
        ReflectionTestUtils.setField(request, "password", password);
        ReflectionTestUtils.setField(request, "name", name);
        ReflectionTestUtils.setField(request, "phone", "01012345678");
        ReflectionTestUtils.setField(request, "organization", "SSAFY");
        return request;
    }

    private AuthRequestDto.Login loginRequest(String email, String password) {
        AuthRequestDto.Login request = new AuthRequestDto.Login();
        ReflectionTestUtils.setField(request, "email", email);
        ReflectionTestUtils.setField(request, "password", password);
        return request;
    }

    private AuthRequestDto.SendPasswordCode sendPasswordCodeRequest(String email) {
        AuthRequestDto.SendPasswordCode request = new AuthRequestDto.SendPasswordCode();
        ReflectionTestUtils.setField(request, "email", email);
        return request;
    }

    private AuthRequestDto.ResetPassword resetPasswordRequest(
            String email,
            String code,
            String newPassword,
            String newPasswordConfirm
    ) {
        AuthRequestDto.ResetPassword request = new AuthRequestDto.ResetPassword();
        ReflectionTestUtils.setField(request, "email", email);
        ReflectionTestUtils.setField(request, "code", code);
        ReflectionTestUtils.setField(request, "newPassword", newPassword);
        ReflectionTestUtils.setField(request, "newPasswordConfirm", newPasswordConfirm);
        return request;
    }

    private Proctor proctor(Integer id, String email, String password, boolean admin) {
        Proctor proctor = Proctor.builder()
                .email(email)
                .password(password)
                .name("홍길동")
                .phone("01012345678")
                .organization("SSAFY")
                .build();

        ReflectionTestUtils.setField(proctor, "id", id);
        ReflectionTestUtils.setField(proctor, "admin", admin);
        return proctor;
    }
}
