package com.ssafy.anvi.app.domain.auth.service;

import com.ssafy.anvi.app.domain.auth.dto.AuthRequestDto;
import com.ssafy.anvi.app.domain.auth.dto.AuthResponseDto;
import com.ssafy.anvi.app.domain.exam.entity.Exam;
import com.ssafy.anvi.app.domain.exam.entity.ExamStatus;
import com.ssafy.anvi.app.domain.exam.entity.Examinee;
import com.ssafy.anvi.app.domain.exam.repository.ExamRepository;
import com.ssafy.anvi.app.domain.exam.repository.ExamStatusRepository;
import com.ssafy.anvi.app.domain.exam.repository.ExamineeRepository;
import com.ssafy.anvi.app.domain.exam.repository.ExamineeStatusRepository;
import com.ssafy.anvi.app.global.exception.BusinessException;
import com.ssafy.anvi.app.global.exception.ErrorCode;
import com.ssafy.anvi.app.global.security.jwt.JwtProvider;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class AuthServiceImpl implements AuthService {
    private final ExamRepository examRepository;
    private final ExamStatusRepository examStatusRepository;
    private final ExamineeRepository examineeRepository;
    private final ExamineeStatusRepository examineeStatusRepository;
    private final JwtProvider jwtProvider;

    @Override
    public AuthResponseDto.Login login(String accessUrl, AuthRequestDto.Login request) {
        Exam exam = examRepository.findByAccessUrlAndDeletedFalse(accessUrl)
                .orElseThrow(() -> new BusinessException(ErrorCode.EXAM_NOT_FOUND));

        String currentStatusCode = examStatusRepository.findTopByExamIdOrderByChangedAtDesc(exam.getId())
                .map(ExamStatus::getCode)
                .orElseThrow(() -> new BusinessException(ErrorCode.EXAM_NOT_FOUND));

        switch(currentStatusCode) {
            case "EXM_CAN" -> throw new BusinessException(ErrorCode.EXAM_CANCELLED);
            case "EXM_PRG" -> throw new BusinessException(ErrorCode.EXAM_ALREADY_STARTED);
            case "EXM_CMP" -> throw new BusinessException(ErrorCode.EXAM_ENDED);
        }

        LocalDateTime now = LocalDateTime.now();

        if(exam.getAdmissionStartAt() != null && now.isBefore(exam.getAdmissionStartAt()))  // 시험 입장 허용 시간 전
            throw new BusinessException(ErrorCode.EXAM_NOT_ADMITTED);
        if(now.isAfter(exam.getScheduledEnd())) // 시험 종료 이후
            throw new BusinessException(ErrorCode.EXAM_ENDED);

        Examinee examinee = examineeRepository.findByExamIdAndPinCodeAndDeletedFalse(exam.getId(), request.pinCode())
                .orElseThrow(() -> new BusinessException(ErrorCode.EXAMINEE_NOT_FOUND));

        // token 발급 & 로그인
        String accessToken = jwtProvider.generateToken(examinee.getId(), exam.getId(), exam.getScheduledEnd());
        return AuthResponseDto.Login.of(accessToken, examinee.getId(), exam);
    }
}
