package com.ssafy.anvi.web.domain.proctor.service;

import com.ssafy.anvi.web.domain.auth.service.EmailVerificationService;
import com.ssafy.anvi.web.domain.auth.service.RefreshTokenService;
import com.ssafy.anvi.web.domain.auth.service.TokenVersionService;
import com.ssafy.anvi.web.domain.proctor.dto.ProctorRequestDto;
import com.ssafy.anvi.web.domain.proctor.dto.ProctorResponseDto;
import com.ssafy.anvi.web.domain.proctor.entity.Proctor;
import com.ssafy.anvi.web.domain.proctor.repository.ProctorRepository;
import com.ssafy.anvi.web.global.exception.BusinessException;
import com.ssafy.anvi.web.global.exception.ErrorCode;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ProctorService {

    private final ProctorRepository proctorRepository;
    private final PasswordEncoder passwordEncoder;
    private final EmailVerificationService emailVerificationService;
    private final RefreshTokenService refreshTokenService;
    private final TokenVersionService tokenVersionService;

    /**
     * 내 정보 조회.
     * 인증된 감독관 ID로 프로필을 조회하며, 존재하지 않으면 PROCTOR_NOT_FOUND를 던진다.
     */
    public ProctorResponseDto.Profile getMe(Integer proctorId) {
        Proctor proctor = proctorRepository.findByIdAndDeletedFalse(proctorId)
                .orElseThrow(() -> new BusinessException(ErrorCode.PROCTOR_NOT_FOUND));

        return ProctorResponseDto.Profile.from(proctor);
    }

    /**
     * 내 정보 수정.
     * 인증된 감독관의 이름/전화번호/소속 기관 중 null이 아닌 값만 반영한다.
     */
    @Transactional
    public ProctorResponseDto.Updated updateMe(Integer proctorId, ProctorRequestDto.Update request) {
        Proctor proctor = proctorRepository.findByIdAndDeletedFalse(proctorId)
                .orElseThrow(() -> new BusinessException(ErrorCode.PROCTOR_NOT_FOUND));

        proctor.updateProfile(request.getName(), request.getPhone(), request.getOrganization());

        return ProctorResponseDto.Updated.from(proctor);
    }

    /**
     * 비밀번호 변경.
     * 변경 성공 시 기존 모든 세션(refresh token) 폐기 → 다른 기기는 강제 로그아웃.
     */
    @Transactional
    public void changePassword(Integer proctorId, ProctorRequestDto.ChangePassword request) {
        Proctor proctor = proctorRepository.findByIdAndDeletedFalse(proctorId)
                .orElseThrow(() -> new BusinessException(ErrorCode.PROCTOR_NOT_FOUND));

        if (!passwordEncoder.matches(request.getCurrentPassword(), proctor.getPassword())) {
            throw new BusinessException(ErrorCode.PASSWORD_MISMATCH);
        }

        proctor.changePassword(passwordEncoder.encode(request.getNewPassword()));
        refreshTokenService.delete(proctorId);
        tokenVersionService.increment(proctorId);   // 잔여 access token 즉시 무효화
    }

    /**
     * 본인 등록 이메일로 탈퇴 인증 코드 발송.
     */
    public void sendWithdrawalCode(Integer proctorId) {
        Proctor proctor = proctorRepository.findByIdAndDeletedFalse(proctorId)
                .orElseThrow(() -> new BusinessException(ErrorCode.PROCTOR_NOT_FOUND));
        emailVerificationService.sendCode(proctor.getEmail(), EmailVerificationService.Purpose.WITHDRAWAL);
    }

    /**
     * 회원 탈퇴.
     * 비밀번호 검증 → 코드 검증 → soft delete + refresh token 폐기.
     * 비밀번호가 코드보다 먼저 검증되어야 잘못된 비밀번호 시 코드가 소진되지 않음.
     */
    @Transactional
    public void withdraw(Integer proctorId, ProctorRequestDto.Withdraw request) {
        Proctor proctor = proctorRepository.findByIdAndDeletedFalse(proctorId)
                .orElseThrow(() -> new BusinessException(ErrorCode.PROCTOR_NOT_FOUND));

        if (!passwordEncoder.matches(request.getCurrentPassword(), proctor.getPassword())) {
            throw new BusinessException(ErrorCode.PASSWORD_MISMATCH);
        }

        emailVerificationService.verifyAndConsume(
                proctor.getEmail(),
                request.getCode(),
                EmailVerificationService.Purpose.WITHDRAWAL
        );

        proctor.delete();
        refreshTokenService.delete(proctor.getId());
        tokenVersionService.increment(proctor.getId());   // 잔여 access token 즉시 무효화
        tokenVersionService.delete(proctor.getId());      // 키 정리 (탈퇴 후 무한 보관 방지)
    }
}
