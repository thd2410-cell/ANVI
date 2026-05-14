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
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.mock;

@ExtendWith(MockitoExtension.class)
class AuthServiceImplTest {

    @Mock ExamRepository examRepository;
    @Mock ExamStatusRepository examStatusRepository;
    @Mock ExamineeRepository examineeRepository;
    @Mock ExamineeStatusRepository examineeStatusRepository;
    @Mock JwtProvider jwtProvider;

    @InjectMocks AuthServiceImpl authService;

    private static final String ACCESS_URL = "abc123ef-uuid";
    private static final String PIN_CODE = "482931";

    private AuthRequestDto.Login validRequest;
    private Exam mockExam;
    private Examinee mockExaminee;

    @BeforeEach
    void setUp() {
        // mock 객체 생성만 — stub은 각 테스트에서 필요한 것만 설정
        validRequest = new AuthRequestDto.Login(PIN_CODE);
        mockExam = mock(Exam.class);
        mockExaminee = mock(Examinee.class);
    }

    @Test
    void 정상_로그인_JWT_반환() {
        given(examRepository.findByAccessUrlAndDeletedFalse(ACCESS_URL)).willReturn(Optional.of(mockExam));
        given(mockExam.getId()).willReturn(7);
        given(mockExam.getTitle()).willReturn("2026 상반기 모의고사");
        given(mockExam.getAdmissionStartAt()).willReturn(LocalDateTime.now().minusHours(1));
        given(mockExam.getScheduledStart()).willReturn(LocalDateTime.now().minusMinutes(30));
        given(mockExam.getScheduledEnd()).willReturn(LocalDateTime.now().plusHours(2));
        ExamStatus scheduledStatus = mock(ExamStatus.class);
        given(scheduledStatus.getCode()).willReturn("EXM_SCH");
        given(examStatusRepository.findTopByExamIdOrderByChangedAtDesc(7)).willReturn(Optional.of(scheduledStatus));
        given(examineeRepository.findByExamIdAndPinCodeAndDeletedFalse(7, PIN_CODE)).willReturn(Optional.of(mockExaminee));
        given(mockExaminee.getId()).willReturn(1);
        given(jwtProvider.generateToken(anyInt(), anyInt(), any())).willReturn("mock.jwt.token");

        AuthResponseDto.Login response = authService.login(ACCESS_URL, validRequest);

        assertThat(response.accessToken()).isEqualTo("mock.jwt.token");
        assertThat(response.examineeId()).isEqualTo(1);
        assertThat(response.examId()).isEqualTo(7);
    }

    @Test
    void 존재하지_않는_시험_EXAM_NOT_FOUND() {
        given(examRepository.findByAccessUrlAndDeletedFalse(any())).willReturn(Optional.empty());

        assertThatThrownBy(() -> authService.login(ACCESS_URL, validRequest))
                .isInstanceOf(BusinessException.class)
                .satisfies(ex -> assertThat(((BusinessException) ex).getErrorCode())
                        .isEqualTo(ErrorCode.EXAM_NOT_FOUND));
    }

    @Test
    void 취소된_시험_EXAM_CANCELLED() {
        ExamStatus cancelledStatus = mock(ExamStatus.class);
        given(cancelledStatus.getCode()).willReturn("EXM_CAN");
        given(examRepository.findByAccessUrlAndDeletedFalse(ACCESS_URL)).willReturn(Optional.of(mockExam));
        given(mockExam.getId()).willReturn(7);
        given(examStatusRepository.findTopByExamIdOrderByChangedAtDesc(7)).willReturn(Optional.of(cancelledStatus));

        assertThatThrownBy(() -> authService.login(ACCESS_URL, validRequest))
                .isInstanceOf(BusinessException.class)
                .satisfies(ex -> assertThat(((BusinessException) ex).getErrorCode())
                        .isEqualTo(ErrorCode.EXAM_CANCELLED));
    }

    @Test
    void 입장_허용_시각_전_EXAM_NOT_ADMITTED() {
        given(examRepository.findByAccessUrlAndDeletedFalse(ACCESS_URL)).willReturn(Optional.of(mockExam));
        ExamStatus scheduledStatus = mock(ExamStatus.class);
        given(scheduledStatus.getCode()).willReturn("EXM_SCH");
        given(examStatusRepository.findTopByExamIdOrderByChangedAtDesc(7)).willReturn(Optional.of(scheduledStatus));
        given(mockExam.getId()).willReturn(7);
        given(mockExam.getAdmissionStartAt()).willReturn(LocalDateTime.now().plusHours(1)); // 미래

        assertThatThrownBy(() -> authService.login(ACCESS_URL, validRequest))
                .isInstanceOf(BusinessException.class)
                .satisfies(ex -> assertThat(((BusinessException) ex).getErrorCode())
                        .isEqualTo(ErrorCode.EXAM_NOT_ADMITTED));
    }

    @Test
    void 시험_종료_EXAM_ENDED() {
        given(examRepository.findByAccessUrlAndDeletedFalse(ACCESS_URL)).willReturn(Optional.of(mockExam));
        ExamStatus scheduledStatus = mock(ExamStatus.class);
        given(scheduledStatus.getCode()).willReturn("EXM_SCH");
        given(examStatusRepository.findTopByExamIdOrderByChangedAtDesc(7)).willReturn(Optional.of(scheduledStatus));
        given(mockExam.getId()).willReturn(7);
        given(mockExam.getAdmissionStartAt()).willReturn(LocalDateTime.now().minusHours(2));
        given(mockExam.getScheduledEnd()).willReturn(LocalDateTime.now().minusHours(1)); // 과거

        assertThatThrownBy(() -> authService.login(ACCESS_URL, validRequest))
                .isInstanceOf(BusinessException.class)
                .satisfies(ex -> assertThat(((BusinessException) ex).getErrorCode())
                        .isEqualTo(ErrorCode.EXAM_ENDED));
    }

    @Test
    void PIN_불일치_EXAMINEE_NOT_FOUND() {
        given(examRepository.findByAccessUrlAndDeletedFalse(ACCESS_URL)).willReturn(Optional.of(mockExam));
        ExamStatus scheduledStatus = mock(ExamStatus.class);
        given(scheduledStatus.getCode()).willReturn("EXM_SCH");
        given(examStatusRepository.findTopByExamIdOrderByChangedAtDesc(7)).willReturn(Optional.of(scheduledStatus));
        given(mockExam.getId()).willReturn(7);
        given(mockExam.getAdmissionStartAt()).willReturn(LocalDateTime.now().minusHours(1));
        given(mockExam.getScheduledEnd()).willReturn(LocalDateTime.now().plusHours(2));
        given(examineeRepository.findByExamIdAndPinCodeAndDeletedFalse(7, PIN_CODE)).willReturn(Optional.empty());

        assertThatThrownBy(() -> authService.login(ACCESS_URL, validRequest))
                .isInstanceOf(BusinessException.class)
                .satisfies(ex -> assertThat(((BusinessException) ex).getErrorCode())
                        .isEqualTo(ErrorCode.EXAMINEE_NOT_FOUND));
    }

    @Test
    void 시험_진행중_EXAM_ALREADY_STARTED() {
        given(examRepository.findByAccessUrlAndDeletedFalse(ACCESS_URL)).willReturn(Optional.of(mockExam));
        given(mockExam.getId()).willReturn(7);
        ExamStatus inProgressStatus = mock(ExamStatus.class);
        given(inProgressStatus.getCode()).willReturn("EXM_PRG");
        given(examStatusRepository.findTopByExamIdOrderByChangedAtDesc(7)).willReturn(Optional.of(inProgressStatus));

        assertThatThrownBy(() -> authService.login(ACCESS_URL, validRequest))
                .isInstanceOf(BusinessException.class)
                .satisfies(ex -> assertThat(((BusinessException) ex).getErrorCode())
                        .isEqualTo(ErrorCode.EXAM_ALREADY_STARTED));
    }

    @Test
    void 시험_완료된_EXAM_ENDED() {
        given(examRepository.findByAccessUrlAndDeletedFalse(ACCESS_URL)).willReturn(Optional.of(mockExam));
        given(mockExam.getId()).willReturn(7);
        ExamStatus completedStatus = mock(ExamStatus.class);
        given(completedStatus.getCode()).willReturn("EXM_CMP");
        given(examStatusRepository.findTopByExamIdOrderByChangedAtDesc(7)).willReturn(Optional.of(completedStatus));

        assertThatThrownBy(() -> authService.login(ACCESS_URL, validRequest))
                .isInstanceOf(BusinessException.class)
                .satisfies(ex -> assertThat(((BusinessException) ex).getErrorCode())
                        .isEqualTo(ErrorCode.EXAM_ENDED));
    }
}