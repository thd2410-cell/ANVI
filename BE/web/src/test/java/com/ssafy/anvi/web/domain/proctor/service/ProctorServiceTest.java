package com.ssafy.anvi.web.domain.proctor.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.ssafy.anvi.web.domain.auth.service.EmailVerificationService;
import com.ssafy.anvi.web.domain.auth.service.RefreshTokenService;
import com.ssafy.anvi.web.domain.auth.service.TokenVersionService;
import com.ssafy.anvi.web.domain.proctor.dto.ProctorRequestDto;
import com.ssafy.anvi.web.domain.proctor.dto.ProctorResponseDto;
import com.ssafy.anvi.web.domain.proctor.entity.Proctor;
import com.ssafy.anvi.web.domain.proctor.repository.ProctorRepository;
import com.ssafy.anvi.web.global.exception.BusinessException;
import com.ssafy.anvi.web.global.exception.ErrorCode;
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
class ProctorServiceTest {

    @Mock
    private ProctorRepository proctorRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private EmailVerificationService emailVerificationService;

    @Mock
    private RefreshTokenService refreshTokenService;

    @Mock
    private TokenVersionService tokenVersionService;

    private ProctorService proctorService;

    @BeforeEach
    void setUp() {
        proctorService = new ProctorService(
                proctorRepository,
                passwordEncoder,
                emailVerificationService,
                refreshTokenService,
                tokenVersionService
        );
    }

    @Test
    @DisplayName("내 정보 조회 시 사용자가 없으면 PROCTOR_NOT_FOUND 예외를 던진다.")
    void getMe_NotFound() {
        when(proctorRepository.findByIdAndDeletedFalse(1)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> proctorService.getMe(1))
                .isInstanceOf(BusinessException.class)
                .extracting("errorCode")
                .isEqualTo(ErrorCode.PROCTOR_NOT_FOUND);
    }

    @Test
    @DisplayName("내 정보 조회 성공 시 프로필 응답으로 매핑한다.")
    void getMe_Success() {
        Proctor proctor = proctor(1, "admin@anvi.io", "encoded");
        when(proctorRepository.findByIdAndDeletedFalse(1)).thenReturn(Optional.of(proctor));

        ProctorResponseDto.Profile result = proctorService.getMe(1);

        assertThat(result.getProctorId()).isEqualTo(1);
        assertThat(result.getEmail()).isEqualTo("admin@anvi.io");
        assertThat(result.getName()).isEqualTo("홍길동");
    }

    @Test
    @DisplayName("내 정보 수정 성공 시 변경 내용을 반영한다.")
    void updateMe_Success() {
        Proctor proctor = proctor(1, "admin@anvi.io", "encoded");
        ProctorRequestDto.Update request = updateRequest("김철수", "01087654321", "ANVI");
        when(proctorRepository.findByIdAndDeletedFalse(1)).thenReturn(Optional.of(proctor));

        ProctorResponseDto.Updated result = proctorService.updateMe(1, request);

        assertThat(result.getProctorId()).isEqualTo(1);
        assertThat(proctor.getName()).isEqualTo("김철수");
        assertThat(proctor.getPhone()).isEqualTo("01087654321");
        assertThat(proctor.getOrganization()).isEqualTo("ANVI");
    }

    @Test
    @DisplayName("비밀번호 변경 시 현재 비밀번호가 다르면 PASSWORD_MISMATCH 예외를 던진다.")
    void changePassword_Mismatch() {
        Proctor proctor = proctor(1, "admin@anvi.io", "encoded");
        ProctorRequestDto.ChangePassword request = changePasswordRequest("Wrong1234!@", "NewPass1234!@");
        when(proctorRepository.findByIdAndDeletedFalse(1)).thenReturn(Optional.of(proctor));
        when(passwordEncoder.matches("Wrong1234!@", "encoded")).thenReturn(false);

        assertThatThrownBy(() -> proctorService.changePassword(1, request))
                .isInstanceOf(BusinessException.class)
                .extracting("errorCode")
                .isEqualTo(ErrorCode.PASSWORD_MISMATCH);

        verify(refreshTokenService, never()).delete(any());
        verify(tokenVersionService, never()).increment(any());
    }

    @Test
    @DisplayName("비밀번호 변경 성공 시 비밀번호를 바꾸고 세션을 폐기한다.")
    void changePassword_Success() {
        Proctor proctor = proctor(1, "admin@anvi.io", "encoded");
        ProctorRequestDto.ChangePassword request = changePasswordRequest("Admin1234!@", "NewPass1234!@");
        when(proctorRepository.findByIdAndDeletedFalse(1)).thenReturn(Optional.of(proctor));
        when(passwordEncoder.matches("Admin1234!@", "encoded")).thenReturn(true);
        when(passwordEncoder.encode("NewPass1234!@")).thenReturn("new-encoded");

        proctorService.changePassword(1, request);

        assertThat(proctor.getPassword()).isEqualTo("new-encoded");
        verify(refreshTokenService).delete(1);
        verify(tokenVersionService).increment(1);
    }

    @Test
    @DisplayName("탈퇴 코드 발송 성공 시 본인 이메일로 인증코드를 발송한다.")
    void sendWithdrawalCode_Success() {
        Proctor proctor = proctor(1, "admin@anvi.io", "encoded");
        when(proctorRepository.findByIdAndDeletedFalse(1)).thenReturn(Optional.of(proctor));

        proctorService.sendWithdrawalCode(1);

        verify(emailVerificationService)
                .sendCode("admin@anvi.io", EmailVerificationService.Purpose.WITHDRAWAL);
    }

    @Test
    @DisplayName("회원 탈퇴 시 현재 비밀번호가 다르면 인증코드를 소진하지 않는다.")
    void withdraw_PasswordMismatch() {
        Proctor proctor = proctor(1, "admin@anvi.io", "encoded");
        ProctorRequestDto.Withdraw request = withdrawRequest("123456", "Wrong1234!@");
        when(proctorRepository.findByIdAndDeletedFalse(1)).thenReturn(Optional.of(proctor));
        when(passwordEncoder.matches("Wrong1234!@", "encoded")).thenReturn(false);

        assertThatThrownBy(() -> proctorService.withdraw(1, request))
                .isInstanceOf(BusinessException.class)
                .extracting("errorCode")
                .isEqualTo(ErrorCode.PASSWORD_MISMATCH);

        verify(emailVerificationService, never()).verifyAndConsume(any(), any(), any());
    }

    @Test
    @DisplayName("회원 탈퇴 성공 시 soft delete 처리하고 토큰 관련 키를 정리한다.")
    void withdraw_Success() {
        Proctor proctor = proctor(1, "admin@anvi.io", "encoded");
        ProctorRequestDto.Withdraw request = withdrawRequest("123456", "Admin1234!@");
        when(proctorRepository.findByIdAndDeletedFalse(1)).thenReturn(Optional.of(proctor));
        when(passwordEncoder.matches("Admin1234!@", "encoded")).thenReturn(true);

        proctorService.withdraw(1, request);

        verify(emailVerificationService)
                .verifyAndConsume("admin@anvi.io", "123456", EmailVerificationService.Purpose.WITHDRAWAL);
        verify(refreshTokenService).delete(1);
        verify(tokenVersionService).increment(1);
        verify(tokenVersionService).delete(1);
        assertThat(proctor.getDeleted()).isTrue();
    }

    private Proctor proctor(Integer id, String email, String password) {
        Proctor proctor = Proctor.builder()
                .email(email)
                .password(password)
                .name("홍길동")
                .phone("01012345678")
                .organization("SSAFY")
                .build();
        ReflectionTestUtils.setField(proctor, "id", id);
        return proctor;
    }

    private ProctorRequestDto.Update updateRequest(String name, String phone, String organization) {
        ProctorRequestDto.Update request = new ProctorRequestDto.Update();
        ReflectionTestUtils.setField(request, "name", name);
        ReflectionTestUtils.setField(request, "phone", phone);
        ReflectionTestUtils.setField(request, "organization", organization);
        return request;
    }

    private ProctorRequestDto.ChangePassword changePasswordRequest(String current, String next) {
        ProctorRequestDto.ChangePassword request = new ProctorRequestDto.ChangePassword();
        ReflectionTestUtils.setField(request, "currentPassword", current);
        ReflectionTestUtils.setField(request, "newPassword", next);
        return request;
    }

    private ProctorRequestDto.Withdraw withdrawRequest(String code, String currentPassword) {
        ProctorRequestDto.Withdraw request = new ProctorRequestDto.Withdraw();
        ReflectionTestUtils.setField(request, "code", code);
        ReflectionTestUtils.setField(request, "currentPassword", currentPassword);
        return request;
    }
}
