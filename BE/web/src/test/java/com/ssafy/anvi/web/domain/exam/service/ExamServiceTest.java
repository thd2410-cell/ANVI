package com.ssafy.anvi.web.domain.exam.service;

import com.ssafy.anvi.web.domain.exam.dto.ExamRequestDto;
import com.ssafy.anvi.web.domain.exam.dto.ExamResponseDto;
import com.ssafy.anvi.web.domain.exam.entity.Exam;
import com.ssafy.anvi.web.domain.exam.entity.ExamStatus;
import com.ssafy.anvi.web.domain.exam.event.ExamCompletedEvent;
import com.ssafy.anvi.web.domain.exam.event.ExamStatusChangedEvent;
import com.ssafy.anvi.web.domain.exam.type.ExamStatusCode;
import com.ssafy.anvi.web.domain.exam.repository.ExamRepository;
import com.ssafy.anvi.web.domain.exam.repository.ExamStatusRepository;
import com.ssafy.anvi.web.domain.detection.repository.DetectionLogRepository;
import com.ssafy.anvi.web.domain.device.service.DeviceService;
import com.ssafy.anvi.web.domain.examinee.entity.Examinee;
import com.ssafy.anvi.web.domain.examinee.entity.ExamineeStatus;
import com.ssafy.anvi.web.domain.examinee.repository.ExamineeRepository;
import com.ssafy.anvi.web.domain.examinee.repository.ExamineeStatusRepository;
import com.ssafy.anvi.web.domain.examinee.service.ExamineeBulkResult;
import com.ssafy.anvi.web.domain.examinee.service.ExamineeService;
import com.ssafy.anvi.web.domain.examinee.type.ExamineeStatusCode;
import com.ssafy.anvi.web.domain.proctor.entity.Proctor;
import com.ssafy.anvi.web.domain.proctor.repository.ProctorRepository;
import com.ssafy.anvi.web.global.exception.BusinessException;
import com.ssafy.anvi.web.global.exception.ErrorCode;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.test.util.ReflectionTestUtils;

import java.lang.reflect.Field;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;

@ExtendWith(MockitoExtension.class)
class ExamServiceTest {

    @Mock private ExamRepository examRepository;
    @Mock private ExamStatusRepository examStatusRepository;
    @Mock private ProctorRepository proctorRepository;
    @Mock private ExamineeRepository examineeRepository;
    @Mock private ExamineeStatusRepository examineeStatusRepository;
    @Mock private DetectionLogRepository detectionLogRepository;
    @Mock private DeviceService deviceService;
    @Mock private ExamineeService examineeService;
    @Mock private ApplicationEventPublisher applicationEventPublisher;

    @InjectMocks
    private ExamService examService;

    private static final Integer PROCTOR_ID = 1;
    private static final Integer OTHER_PROCTOR_ID = 99;
    private static final Integer EXAM_ID = 10;
    private static final String BASE_URL = "http://localhost:9090";

    @BeforeEach
    void setUp() {
        ReflectionTestUtils.setField(examService, "baseUrl", BASE_URL);
        // self-proxy 를 자기 자신으로 주입 — 단위 테스트에선 트랜잭션 propagation 자체가 검증 대상이 아니라
        // self.createExamCore(...) 호출이 실제 메서드 실행으로 위임되면 충분.
        ReflectionTestUtils.setField(examService, "self", examService);
    }

    // ============================================================ createExam
    @Test
    @DisplayName("시험 생성 성공 시 초기 EXM_SCH 이력이 함께 저장되고 accessUrl이 baseUrl 기반으로 조립된다.")
    void createExam_ValidRequest_SavesExamAndInitialStatus() {
        // Given
        Proctor proctor = proctorWithId(PROCTOR_ID);
        given(proctorRepository.findByIdAndDeletedFalse(PROCTOR_ID)).willReturn(Optional.of(proctor));

        ExamRequestDto.Create request = createRequest(
                "중간고사",
                LocalDateTime.of(2026, 5, 1, 9, 0),
                LocalDateTime.of(2026, 5, 1, 11, 0)
        );

        Exam saved = examWithId(EXAM_ID, proctor);
        given(examRepository.save(any(Exam.class))).willReturn(saved);

        // When
        ExamResponseDto.Created result = examService.createExam(PROCTOR_ID, request);

        // Then
        assertThat(result.getExamId()).isEqualTo(EXAM_ID);
        assertThat(result.getAccessUrl()).startsWith(BASE_URL + "/exam/");

        ArgumentCaptor<ExamStatus> statusCaptor = ArgumentCaptor.forClass(ExamStatus.class);
        verify(examStatusRepository, times(1)).save(statusCaptor.capture());
        assertThat(statusCaptor.getValue().getCode()).isEqualTo(ExamStatusCode.SCHEDULED.dbCode());
    }

    @Test
    @DisplayName("시험 생성 시 감독관이 존재하지 않으면 PROCTOR_NOT_FOUND 예외가 발생한다.")
    void createExam_ProctorNotFound_ThrowsBusinessException() {
        // Given
        given(proctorRepository.findByIdAndDeletedFalse(PROCTOR_ID)).willReturn(Optional.empty());

        // When & Then
        assertThatThrownBy(() -> examService.createExam(PROCTOR_ID, createRequest("t",
                LocalDateTime.now(), LocalDateTime.now().plusHours(1))))
                .isInstanceOf(BusinessException.class)
                .extracting("errorCode").isEqualTo(ErrorCode.PROCTOR_NOT_FOUND);

        verify(examRepository, never()).save(any());
        verify(examStatusRepository, never()).save(any());
    }

    @Test
    @DisplayName("시험 생성 시 시작 시각이 종료 시각보다 같거나 늦으면 EXAM_INVALID_SCHEDULE 예외가 발생한다.")
    void createExam_InvalidSchedule_ThrowsEXAM_INVALID_SCHEDULE() {
        // Given
        given(proctorRepository.findByIdAndDeletedFalse(PROCTOR_ID))
                .willReturn(Optional.of(proctorWithId(PROCTOR_ID)));

        LocalDateTime sameTime = LocalDateTime.of(2026, 5, 1, 9, 0);
        ExamRequestDto.Create request = createRequest("t", sameTime, sameTime);

        // When & Then
        assertThatThrownBy(() -> examService.createExam(PROCTOR_ID, request))
                .isInstanceOf(BusinessException.class)
                .extracting("errorCode").isEqualTo(ErrorCode.EXAM_INVALID_SCHEDULE);
    }

    @Test
    @DisplayName("Composite: bulkRegister 의 successes / failures 가 응답에 그대로 매핑된다.")
    void createExam_WithExaminees_MapsBulkResultIntoResponse() {
        // Given
        Proctor proctor = proctorWithId(PROCTOR_ID);
        given(proctorRepository.findByIdAndDeletedFalse(PROCTOR_ID)).willReturn(Optional.of(proctor));
        Exam saved = examWithId(EXAM_ID, proctor);
        given(examRepository.save(any(Exam.class))).willReturn(saved);

        // ExamineeService.bulkRegister 가 1명 성공 + 1명 실패를 반환한다고 mock
        Examinee e1 = mock(Examinee.class);
        given(e1.getId()).willReturn(101);
        given(e1.getName()).willReturn("김철수");
        given(e1.getPinCode()).willReturn("111111");
        given(e1.getCreatedAt()).willReturn(LocalDateTime.of(2026, 4, 24, 10, 0));

        ExamineeBulkResult bulk = ExamineeBulkResult.builder()
                .addSuccess(e1)
                .addFailure(ExamineeBulkResult.FailureItem.of(
                        1, "이몽룡", "lee@s.com", ErrorCode.EXAMINEE_DUPLICATE_EMAIL))
                .build();
        given(examineeService.bulkRegister(eq(saved), any())).willReturn(bulk);

        ExamRequestDto.Create request = createRequest("중간고사",
                LocalDateTime.of(2026, 5, 1, 9, 0), LocalDateTime.of(2026, 5, 1, 11, 0));
        ReflectionTestUtils.setField(request, "examinees", List.of(
                mock(com.ssafy.anvi.web.domain.examinee.dto.ExamineeRequestDto.Register.class),
                mock(com.ssafy.anvi.web.domain.examinee.dto.ExamineeRequestDto.Register.class)
        ));

        // When
        ExamResponseDto.Created result = examService.createExam(PROCTOR_ID, request);

        // Then — 시험은 commit, 성공/실패 양쪽 응답에 모두 포함
        assertThat(result.getExamId()).isEqualTo(EXAM_ID);
        assertThat(result.getExaminees()).hasSize(1);
        assertThat(result.getExaminees().get(0).getExamineeId()).isEqualTo(101);
        assertThat(result.getExaminees().get(0).getPinCode()).isEqualTo("111111");
        assertThat(result.getExamineeFailures()).hasSize(1);
        assertThat(result.getExamineeFailures().get(0).getIndex()).isEqualTo(1);
        assertThat(result.getExamineeFailures().get(0).getErrorCode()).isEqualTo("EXAMINEE-006");
        verify(examineeService, times(1)).bulkRegister(eq(saved), any());
    }

    @Test
    @DisplayName("Composite: examinees 가 null 이면 bulkRegister 가 호출되어 empty 결과 반환 → 응답 examinees / failures 둘 다 null.")
    void createExam_NoExaminees_BackwardCompat() {
        // Given
        Proctor proctor = proctorWithId(PROCTOR_ID);
        given(proctorRepository.findByIdAndDeletedFalse(PROCTOR_ID)).willReturn(Optional.of(proctor));
        Exam saved = examWithId(EXAM_ID, proctor);
        given(examRepository.save(any(Exam.class))).willReturn(saved);
        given(examineeService.bulkRegister(eq(saved), any())).willReturn(ExamineeBulkResult.empty());

        ExamRequestDto.Create request = createRequest("중간고사",
                LocalDateTime.of(2026, 5, 1, 9, 0), LocalDateTime.of(2026, 5, 1, 11, 0));

        // When
        ExamResponseDto.Created result = examService.createExam(PROCTOR_ID, request);

        // Then — 빈 결과 → 응답 두 필드 모두 null
        assertThat(result.getExaminees()).isNull();
        assertThat(result.getExamineeFailures()).isNull();
        verify(examineeService, times(1)).bulkRegister(eq(saved), any());
    }

    @Test
    @DisplayName("Composite: 모든 응시자가 실패해도 시험은 commit 된다 (partial-success 정책).")
    void createExam_AllExamineesFail_ExamStillCommitted() {
        // Given
        Proctor proctor = proctorWithId(PROCTOR_ID);
        given(proctorRepository.findByIdAndDeletedFalse(PROCTOR_ID)).willReturn(Optional.of(proctor));
        Exam saved = examWithId(EXAM_ID, proctor);
        given(examRepository.save(any(Exam.class))).willReturn(saved);

        // 2명 모두 실패 (정원 초과 같은 케이스 — 응시자 수가 maxExaminees 보다 많아 첫 번째부터 실패)
        ExamineeBulkResult allFail = ExamineeBulkResult.builder()
                .addFailure(ExamineeBulkResult.FailureItem.of(
                        0, "김", "kim@s.com", ErrorCode.EXAMINEE_EXAM_FULL))
                .addFailure(ExamineeBulkResult.FailureItem.of(
                        1, "이", "lee@s.com", ErrorCode.EXAMINEE_EXAM_FULL))
                .build();
        given(examineeService.bulkRegister(eq(saved), any())).willReturn(allFail);

        ExamRequestDto.Create request = createRequest("중간고사",
                LocalDateTime.of(2026, 5, 1, 9, 0), LocalDateTime.of(2026, 5, 1, 11, 0));
        ReflectionTestUtils.setField(request, "examinees", List.of(
                mock(com.ssafy.anvi.web.domain.examinee.dto.ExamineeRequestDto.Register.class),
                mock(com.ssafy.anvi.web.domain.examinee.dto.ExamineeRequestDto.Register.class)
        ));

        // When
        ExamResponseDto.Created result = examService.createExam(PROCTOR_ID, request);

        // Then — 시험은 살아있고, 응시자는 0명 + 실패 정보 2건
        assertThat(result.getExamId()).isEqualTo(EXAM_ID);
        assertThat(result.getExaminees()).isNull();
        assertThat(result.getExamineeFailures()).hasSize(2);
        assertThat(result.getExamineeFailures()).allSatisfy(f ->
                assertThat(f.getErrorCode()).isEqualTo("EXAMINEE-003"));
        // 시험 INSERT 와 초기 상태 INSERT 는 발생함
        verify(examRepository, times(1)).save(any(Exam.class));
        verify(examStatusRepository, times(1)).save(any(ExamStatus.class));
    }

    // ============================================================ updateExam
    @Test
    @DisplayName("SCHEDULED 상태 시험 수정 시 null이 아닌 필드만 반영된다.")
    void updateExam_ValidRequest_OnlyNonNullFieldsApplied() {
        // Given
        Exam exam = examWithId(EXAM_ID, proctorWithId(PROCTOR_ID));
        given(examRepository.findByIdAndDeletedFalse(EXAM_ID)).willReturn(Optional.of(exam));
        given(examStatusRepository.findTopByExamIdOrderByChangedAtDescIdDesc(EXAM_ID))
                .willReturn(Optional.of(statusOf(exam, ExamStatusCode.SCHEDULED.dbCode())));

        ExamRequestDto.Update request = updateRequest("새 제목", null, null);

        // When
        ExamResponseDto.Updated result = examService.updateExam(PROCTOR_ID, EXAM_ID, request);

        // Then
        assertThat(result.getExamId()).isEqualTo(EXAM_ID);
        assertThat(exam.getTitle()).isEqualTo("새 제목");
    }

    @Test
    @DisplayName("IN_PROGRESS 상태 시험 수정 시 EXAM_NOT_EDITABLE 예외가 발생한다.")
    void updateExam_NotScheduledStatus_ThrowsEXAM_NOT_EDITABLE() {
        // Given
        Exam exam = examWithId(EXAM_ID, proctorWithId(PROCTOR_ID));
        given(examRepository.findByIdAndDeletedFalse(EXAM_ID)).willReturn(Optional.of(exam));
        given(examStatusRepository.findTopByExamIdOrderByChangedAtDescIdDesc(EXAM_ID))
                .willReturn(Optional.of(statusOf(exam, ExamStatusCode.IN_PROGRESS.dbCode())));

        // When & Then
        assertThatThrownBy(() -> examService.updateExam(PROCTOR_ID, EXAM_ID, updateRequest("x", null, null)))
                .isInstanceOf(BusinessException.class)
                .extracting("errorCode").isEqualTo(ErrorCode.EXAM_NOT_EDITABLE);
    }

    @Test
    @DisplayName("다른 감독관의 시험을 수정하려 하면 EXAM_NOT_FOUND 예외 (존재 여부 비공개 정책).")
    void updateExam_OtherProctorOwns_ThrowsEXAM_NOT_FOUND() {
        // Given
        Exam exam = examWithId(EXAM_ID, proctorWithId(OTHER_PROCTOR_ID));
        given(examRepository.findByIdAndDeletedFalse(EXAM_ID)).willReturn(Optional.of(exam));

        // When & Then — resource ID enumeration 방지: 타 감독관 시험도 NOT_FOUND 로 통일
        assertThatThrownBy(() -> examService.updateExam(PROCTOR_ID, EXAM_ID, updateRequest("x", null, null)))
                .isInstanceOf(BusinessException.class)
                .extracting("errorCode").isEqualTo(ErrorCode.EXAM_NOT_FOUND);
    }

    // ============================================================ deleteExam
    @Test
    @DisplayName("SCHEDULED 상태 시험 삭제 시 BaseEntity.delete() 가 호출되어 deleted=true 가 된다.")
    void deleteExam_ScheduledStatus_MarksDeleted() {
        // Given
        Exam exam = examWithId(EXAM_ID, proctorWithId(PROCTOR_ID));
        given(examRepository.findByIdAndDeletedFalse(EXAM_ID)).willReturn(Optional.of(exam));
        given(examStatusRepository.findTopByExamIdOrderByChangedAtDescIdDesc(EXAM_ID))
                .willReturn(Optional.of(statusOf(exam, ExamStatusCode.SCHEDULED.dbCode())));

        // When
        ExamResponseDto.Message msg = examService.deleteExam(PROCTOR_ID, EXAM_ID);

        // Then
        assertThat(exam.getDeleted()).isTrue();
        assertThat(msg.getMessage()).contains("삭제");
    }

    // ============================================================ changeStatus
    @Test
    @DisplayName("SCHEDULED → IN_PROGRESS 전이가 허용되어 새 이력이 저장된다 + EXM_CMP 가 아니므로 ExamCompletedEvent publish 안 함.")
    void changeStatus_ScheduledToInProgress_SavesNewStatus() {
        // Given
        Exam exam = examWithId(EXAM_ID, proctorWithId(PROCTOR_ID));
        given(examRepository.findByIdAndDeletedFalse(EXAM_ID)).willReturn(Optional.of(exam));
        given(examStatusRepository.findTopByExamIdOrderByChangedAtDescIdDesc(EXAM_ID))
                .willReturn(Optional.of(statusOf(exam, ExamStatusCode.SCHEDULED.dbCode())));
        given(examStatusRepository.save(any(ExamStatus.class)))
                .willAnswer(inv -> inv.getArgument(0));

        ExamRequestDto.ChangeStatus request = changeStatusRequest(ExamStatusCode.IN_PROGRESS.dbCode());

        // When
        ExamResponseDto.StatusChanged result = examService.changeStatus(PROCTOR_ID, EXAM_ID, request);

        // Then
        assertThat(result.getStatusCode()).isEqualTo(ExamStatusCode.IN_PROGRESS.dbCode());
        verify(applicationEventPublisher, never()).publishEvent(any(ExamCompletedEvent.class));
    }

    @Test
    @DisplayName("IN_PROGRESS → COMPLETED 전이 시 ExamCompletedEvent 가 publish 된다.")
    void changeStatus_InProgressToCompleted_PublishesEvent() {
        // Given
        Exam exam = examWithId(EXAM_ID, proctorWithId(PROCTOR_ID));
        given(examRepository.findByIdAndDeletedFalse(EXAM_ID)).willReturn(Optional.of(exam));
        given(examStatusRepository.findTopByExamIdOrderByChangedAtDescIdDesc(EXAM_ID))
                .willReturn(Optional.of(statusOf(exam, ExamStatusCode.IN_PROGRESS.dbCode())));
        given(examStatusRepository.save(any(ExamStatus.class)))
                .willAnswer(inv -> inv.getArgument(0));

        ExamRequestDto.ChangeStatus request = changeStatusRequest(ExamStatusCode.COMPLETED.dbCode());

        // When
        examService.changeStatus(PROCTOR_ID, EXAM_ID, request);

        // Then
        ArgumentCaptor<ExamCompletedEvent> captor = ArgumentCaptor.forClass(ExamCompletedEvent.class);
        verify(applicationEventPublisher, times(1)).publishEvent(captor.capture());
        assertThat(captor.getValue().examId()).isEqualTo(EXAM_ID);
    }

    @Test
    @DisplayName("SCHEDULED → CANCELLED 전이는 정상 저장되지만 ExamCompletedEvent 는 publish 되지 않는다.")
    void changeStatus_ScheduledToCancelled_DoesNotPublishEvent() {
        // Given
        Exam exam = examWithId(EXAM_ID, proctorWithId(PROCTOR_ID));
        given(examRepository.findByIdAndDeletedFalse(EXAM_ID)).willReturn(Optional.of(exam));
        given(examStatusRepository.findTopByExamIdOrderByChangedAtDescIdDesc(EXAM_ID))
                .willReturn(Optional.of(statusOf(exam, ExamStatusCode.SCHEDULED.dbCode())));
        given(examStatusRepository.save(any(ExamStatus.class)))
                .willAnswer(inv -> inv.getArgument(0));

        // When
        examService.changeStatus(PROCTOR_ID, EXAM_ID,
                changeStatusRequest(ExamStatusCode.CANCELLED.dbCode()));

        // Then
        verify(applicationEventPublisher, never()).publishEvent(any(ExamCompletedEvent.class));
    }

    @Test
    @DisplayName("정의되지 않은 상태 코드(EXM_XYZ)로 변경 시 EXAM_INVALID_STATUS_CODE 예외가 발생한다.")
    void changeStatus_UndefinedCode_ThrowsEXAM_INVALID_STATUS_CODE() {
        // Given
        Exam exam = examWithId(EXAM_ID, proctorWithId(PROCTOR_ID));
        given(examRepository.findByIdAndDeletedFalse(EXAM_ID)).willReturn(Optional.of(exam));

        // When & Then
        assertThatThrownBy(() -> examService.changeStatus(
                PROCTOR_ID, EXAM_ID, changeStatusRequest("EXM_XYZ")))
                .isInstanceOf(BusinessException.class)
                .extracting("errorCode").isEqualTo(ErrorCode.EXAM_INVALID_STATUS_CODE);
    }

    @Test
    @DisplayName("COMPLETED 상태에서 IN_PROGRESS 로 되돌리면 EXAM_INVALID_STATUS_TRANSITION 예외가 발생한다.")
    void changeStatus_CompletedToInProgress_ThrowsEXAM_INVALID_STATUS_TRANSITION() {
        // Given
        Exam exam = examWithId(EXAM_ID, proctorWithId(PROCTOR_ID));
        given(examRepository.findByIdAndDeletedFalse(EXAM_ID)).willReturn(Optional.of(exam));
        given(examStatusRepository.findTopByExamIdOrderByChangedAtDescIdDesc(EXAM_ID))
                .willReturn(Optional.of(statusOf(exam, ExamStatusCode.COMPLETED.dbCode())));

        // When & Then
        assertThatThrownBy(() -> examService.changeStatus(
                PROCTOR_ID, EXAM_ID, changeStatusRequest(ExamStatusCode.IN_PROGRESS.dbCode())))
                .isInstanceOf(BusinessException.class)
                .extracting("errorCode").isEqualTo(ErrorCode.EXAM_INVALID_STATUS_TRANSITION);
    }

    @Test
    @DisplayName("SCHEDULED → IN_PROGRESS 전이 시 ExamStatusChangedEvent(IN_PROGRESS) 가 publish 된다.")
    void changeStatus_InProgress_PublishesExamStatusChangedEvent() {
        // given
        Exam exam = examWithId(EXAM_ID, proctorWithId(PROCTOR_ID));
        given(examRepository.findByIdAndDeletedFalse(EXAM_ID)).willReturn(Optional.of(exam));
        given(examStatusRepository.findTopByExamIdOrderByChangedAtDescIdDesc(EXAM_ID))
                .willReturn(Optional.of(statusOf(exam, ExamStatusCode.SCHEDULED.dbCode())));
        given(examStatusRepository.save(any(ExamStatus.class))).willAnswer(inv -> inv.getArgument(0));

        // when
        examService.changeStatus(PROCTOR_ID, EXAM_ID, changeStatusRequest(ExamStatusCode.IN_PROGRESS.dbCode()));

        // then — record equals 로 정확한 인자 검증. Redis publish 는 listener (AFTER_COMMIT) 가 담당.
        verify(applicationEventPublisher)
                .publishEvent(new ExamStatusChangedEvent(EXAM_ID, ExamStatusCode.IN_PROGRESS));
    }

    @Test
    @DisplayName("IN_PROGRESS → COMPLETED 전이 시 ExamStatusChangedEvent(COMPLETED) 가 publish 된다.")
    void changeStatus_Completed_PublishesExamStatusChangedEvent() {
        // given
        Exam exam = examWithId(EXAM_ID, proctorWithId(PROCTOR_ID));
        given(examRepository.findByIdAndDeletedFalse(EXAM_ID)).willReturn(Optional.of(exam));
        given(examStatusRepository.findTopByExamIdOrderByChangedAtDescIdDesc(EXAM_ID))
                .willReturn(Optional.of(statusOf(exam, ExamStatusCode.IN_PROGRESS.dbCode())));
        given(examStatusRepository.save(any(ExamStatus.class))).willAnswer(inv -> inv.getArgument(0));

        // when
        examService.changeStatus(PROCTOR_ID, EXAM_ID, changeStatusRequest(ExamStatusCode.COMPLETED.dbCode()));

        // then — ExamStatusChangedEvent + ExamCompletedEvent 둘 다 publish (목적 분리)
        verify(applicationEventPublisher)
                .publishEvent(new ExamStatusChangedEvent(EXAM_ID, ExamStatusCode.COMPLETED));
    }

    @Test
    @DisplayName("SCHEDULED → CANCELLED 전이 시 ExamStatusChangedEvent(CANCELLED) 가 publish 된다.")
    void changeStatus_Cancelled_PublishesExamStatusChangedEvent() {
        // given
        Exam exam = examWithId(EXAM_ID, proctorWithId(PROCTOR_ID));
        given(examRepository.findByIdAndDeletedFalse(EXAM_ID)).willReturn(Optional.of(exam));
        given(examStatusRepository.findTopByExamIdOrderByChangedAtDescIdDesc(EXAM_ID))
                .willReturn(Optional.of(statusOf(exam, ExamStatusCode.SCHEDULED.dbCode())));
        given(examStatusRepository.save(any(ExamStatus.class))).willAnswer(inv -> inv.getArgument(0));

        // when
        examService.changeStatus(PROCTOR_ID, EXAM_ID, changeStatusRequest(ExamStatusCode.CANCELLED.dbCode()));

        // then
        verify(applicationEventPublisher)
                .publishEvent(new ExamStatusChangedEvent(EXAM_ID, ExamStatusCode.CANCELLED));
    }

    @Test
    @DisplayName("EXM_CMP 전이 시 응시자 전체가 최신 상태에 따라 TKR_CMP / TKR_ABS 로 일괄 INSERT 된다.")
    void changeStatus_Completed_FinalizesExamineeStatuses_RegToAbsConToCmp() {
        // Given
        Exam exam = examWithId(EXAM_ID, proctorWithId(PROCTOR_ID));
        given(examRepository.findByIdAndDeletedFalse(EXAM_ID)).willReturn(Optional.of(exam));
        given(examStatusRepository.findTopByExamIdOrderByChangedAtDescIdDesc(EXAM_ID))
                .willReturn(Optional.of(statusOf(exam, ExamStatusCode.IN_PROGRESS.dbCode())));
        given(examStatusRepository.save(any(ExamStatus.class)))
                .willAnswer(inv -> inv.getArgument(0));

        // 응시자 3명: e1=TKR_REG (미접속), e2/e3=TKR_CON (접속)
        Examinee e1 = examineeWithId(1, exam);
        Examinee e2 = examineeWithId(2, exam);
        Examinee e3 = examineeWithId(3, exam);
        given(examineeRepository.findAllByExamIdAndDeletedFalse(EXAM_ID))
                .willReturn(List.of(e1, e2, e3));
        given(examineeStatusRepository.findLatestByExamineeIds(List.of(1, 2, 3)))
                .willReturn(List.<Object[]>of(
                        new Object[]{1, ExamineeStatusCode.REGISTERED.dbCode(), LocalDateTime.now()},
                        new Object[]{2, ExamineeStatusCode.CONNECTED.dbCode(), LocalDateTime.now()},
                        new Object[]{3, ExamineeStatusCode.CONNECTED.dbCode(), LocalDateTime.now()}
                ));

        // When
        examService.changeStatus(PROCTOR_ID, EXAM_ID,
                changeStatusRequest(ExamStatusCode.COMPLETED.dbCode()));

        // Then — saveAll 1회 + 3건 (TKR_ABS 1, TKR_CMP 2)
        ArgumentCaptor<List<ExamineeStatus>> captor = ArgumentCaptor.forClass(List.class);
        verify(examineeStatusRepository, times(1)).saveAll(captor.capture());

        List<String> savedCodes = captor.getValue().stream()
                .map(ExamineeStatus::getCode)
                .toList();

        assertThat(savedCodes).containsExactlyInAnyOrder(
                ExamineeStatusCode.ABSENT.dbCode(),     // e1: REG → ABS
                ExamineeStatusCode.COMPLETED.dbCode(),  // e2: CON → CMP
                ExamineeStatusCode.COMPLETED.dbCode()   // e3: CON → CMP
        );
    }   // ← 메서드 닫는 중괄호

    @Test
    @DisplayName("EXM_CMP 전이 시 이미 TKR_CMP / TKR_ABS 인 응시자는 skip 되고 전이 가능한 응시자만 INSERT 된다.")
    void changeStatus_Completed_SkipsAlreadyFinalizedExaminees() {
        // Given
        Exam exam = examWithId(EXAM_ID, proctorWithId(PROCTOR_ID));
        given(examRepository.findByIdAndDeletedFalse(EXAM_ID)).willReturn(Optional.of(exam));
        given(examStatusRepository.findTopByExamIdOrderByChangedAtDescIdDesc(EXAM_ID))
                .willReturn(Optional.of(statusOf(exam, ExamStatusCode.IN_PROGRESS.dbCode())));
        given(examStatusRepository.save(any(ExamStatus.class)))
                .willAnswer(inv -> inv.getArgument(0));

        // 응시자 3명: e1=TKR_CMP (이미 완료, skip), e2=TKR_ABS (이미 결석, skip), e3=TKR_REG (→ ABS)
        Examinee e1 = examineeWithId(1, exam);
        Examinee e2 = examineeWithId(2, exam);
        Examinee e3 = examineeWithId(3, exam);
        given(examineeRepository.findAllByExamIdAndDeletedFalse(EXAM_ID))
                .willReturn(List.of(e1, e2, e3));
        given(examineeStatusRepository.findLatestByExamineeIds(List.of(1, 2, 3)))
                .willReturn(List.<Object[]>of(
                        new Object[]{1, ExamineeStatusCode.COMPLETED.dbCode(), LocalDateTime.now()},
                        new Object[]{2, ExamineeStatusCode.ABSENT.dbCode(),    LocalDateTime.now()},
                        new Object[]{3, ExamineeStatusCode.REGISTERED.dbCode(),LocalDateTime.now()}
                ));

        // When
        examService.changeStatus(PROCTOR_ID, EXAM_ID,
                changeStatusRequest(ExamStatusCode.COMPLETED.dbCode()));

        // Then — saveAll 1회, 1건만 (e3: TKR_ABS)
        ArgumentCaptor<List<ExamineeStatus>> captor = ArgumentCaptor.forClass(List.class);
        verify(examineeStatusRepository, times(1)).saveAll(captor.capture());

        List<ExamineeStatus> saved = captor.getValue();
        assertThat(saved).hasSize(1);
        assertThat(saved.get(0).getCode()).isEqualTo(ExamineeStatusCode.ABSENT.dbCode());
    }

    @Test
    @DisplayName("응시자가 없는 시험을 종료해도 saveAll 호출 없이 정상 처리된다.")
    void changeStatus_Completed_NoExaminees_DoesNotCallSaveAll() {
        // Given
        Exam exam = examWithId(EXAM_ID, proctorWithId(PROCTOR_ID));
        given(examRepository.findByIdAndDeletedFalse(EXAM_ID)).willReturn(Optional.of(exam));
        given(examStatusRepository.findTopByExamIdOrderByChangedAtDescIdDesc(EXAM_ID))
                .willReturn(Optional.of(statusOf(exam, ExamStatusCode.IN_PROGRESS.dbCode())));
        given(examStatusRepository.save(any(ExamStatus.class)))
                .willAnswer(inv -> inv.getArgument(0));

        given(examineeRepository.findAllByExamIdAndDeletedFalse(EXAM_ID))
                .willReturn(List.of());

        // When
        examService.changeStatus(PROCTOR_ID, EXAM_ID,
                changeStatusRequest(ExamStatusCode.COMPLETED.dbCode()));

        // Then — saveAll 호출 안 됨, findLatestByExamineeIds 도 호출 안 됨 (early return)
        verify(examineeStatusRepository, never()).saveAll(any());
        verify(examineeStatusRepository, never()).findLatestByExamineeIds(any());
    }

    // ============================================================ getExamDetail
    @Test
    @DisplayName("존재하지 않는 examId 조회 시 EXAM_NOT_FOUND 예외가 발생한다.")
    void getExamDetail_NotFound_ThrowsEXAM_NOT_FOUND() {
        // Given
        given(examRepository.findByIdAndDeletedFalse(EXAM_ID)).willReturn(Optional.empty());

        // When & Then
        assertThatThrownBy(() -> examService.getExamDetail(PROCTOR_ID, EXAM_ID))
                .isInstanceOf(BusinessException.class)
                .extracting("errorCode").isEqualTo(ErrorCode.EXAM_NOT_FOUND);
    }

    @Test
    @DisplayName("상세 조회 시 currentStatus 가 value 문자열로 매핑되어 반환된다.")
    void getExamDetail_ScheduledStatus_ReturnsMappedValue() {
        // Given
        Exam exam = examWithId(EXAM_ID, proctorWithId(PROCTOR_ID));
        given(examRepository.findByIdAndDeletedFalse(EXAM_ID)).willReturn(Optional.of(exam));
        given(examStatusRepository.findTopByExamIdOrderByChangedAtDescIdDesc(EXAM_ID))
                .willReturn(Optional.of(statusOf(exam, ExamStatusCode.SCHEDULED.dbCode())));

        // When
        ExamResponseDto.Detail detail = examService.getExamDetail(PROCTOR_ID, EXAM_ID);

        // Then
        assertThat(detail.getCurrentStatus()).isEqualTo("SCHEDULED");
        assertThat(detail.getAccessUrl()).startsWith(BASE_URL + "/exam/");
    }

    // ============================================================ getCalendar
    @Test
    @DisplayName("같은 날짜에 SCHEDULED 와 IN_PROGRESS 가 섞이면 우선순위로 IN_PROGRESS 가 노출된다.")
    void getCalendar_GroupsByDateAndPicksHighestPriority() {
        // Given
        LocalDateTime t1 = LocalDateTime.of(2026, 5, 1, 9, 0);
        LocalDateTime t2 = LocalDateTime.of(2026, 5, 1, 14, 0);
        Exam e1 = examWithId(11, proctorWithId(PROCTOR_ID), t1);
        Exam e2 = examWithId(12, proctorWithId(PROCTOR_ID), t2);

        given(examRepository.findAllInMonth(eq(PROCTOR_ID), any(), any()))
                .willReturn(List.of(e1, e2));
        given(examStatusRepository.findLatestByExamIds(List.of(11, 12)))
                .willReturn(List.<Object[]>of(
                        new Object[]{11, ExamStatusCode.SCHEDULED.dbCode(), null},
                        new Object[]{12, ExamStatusCode.IN_PROGRESS.dbCode(), null}
                ));

        // When
        ExamResponseDto.Calendar cal = examService.getCalendar(PROCTOR_ID, "2026-05");

        // Then
        assertThat(cal.getYearMonth()).isEqualTo("2026-05");
        assertThat(cal.getItems()).singleElement()
                .satisfies(item -> {
                    assertThat(item.getDate()).isEqualTo(LocalDate.of(2026, 5, 1));
                    assertThat(item.getCurrentStatus()).isEqualTo("IN_PROGRESS");
                });
    }

    @Test
    @DisplayName("해당 월에 시험이 없으면 빈 items 가 반환된다.")
    void getCalendar_EmptyMonth_ReturnsEmptyItems() {
        // Given
        given(examRepository.findAllInMonth(eq(PROCTOR_ID), any(), any())).willReturn(List.of());

        // When
        ExamResponseDto.Calendar cal = examService.getCalendar(PROCTOR_ID, "2026-05");

        // Then
        assertThat(cal.getItems()).isEmpty();
        verify(examStatusRepository, never()).findLatestByExamIds(any());
    }

    @Test
    @DisplayName("yearMonth 형식이 잘못되면 EXAM_INVALID_YEAR_MONTH 예외가 발생한다.")
    void getCalendar_InvalidYearMonth_ThrowsEXAM_INVALID_YEAR_MONTH() {
        assertThatThrownBy(() -> examService.getCalendar(PROCTOR_ID, "2026/05"))
                .isInstanceOf(BusinessException.class)
                .extracting("errorCode").isEqualTo(ErrorCode.EXAM_INVALID_YEAR_MONTH);
    }

    // ============================================================ listByDate
    @Test
    @DisplayName("당일 시험 조회 시 페이지 결과에 currentStatus 와 ExamineeRepository 의 카운트가 매핑된다.")
    void listByDate_ReturnsPageWithStatusValues() {
        // Given
        Exam exam = examWithId(EXAM_ID, proctorWithId(PROCTOR_ID));
        Page<Exam> page = new PageImpl<>(List.of(exam), PageRequest.of(0, 1), 1);
        given(examRepository.findByProctorIdAndDateRange(eq(PROCTOR_ID), any(), any(), any(Pageable.class)))
                .willReturn(page);
        given(examStatusRepository.findLatestByExamIds(List.of(EXAM_ID)))
                .willReturn(List.<Object[]>of(new Object[]{EXAM_ID, ExamStatusCode.SCHEDULED.dbCode(), null}));
        given(examineeRepository.countByExamIdsGroupByExamId(List.of(EXAM_ID)))
                .willReturn(List.<Object[]>of(new Object[]{EXAM_ID, 3L}));

        // When
        ExamResponseDto.ExamList result = examService.listByDate(PROCTOR_ID, LocalDate.of(2026, 5, 1), 0, 1);

        // Then
        assertThat(result.getTotalElements()).isEqualTo(1);
        assertThat(result.getExams()).singleElement()
                .satisfies(info -> {
                    assertThat(info.getCurrentStatus()).isEqualTo("SCHEDULED");
                    assertThat(info.getExamineeCount()).isEqualTo(3);
                });
    }

    // ============================================================ listCursor
    @Test
    @DisplayName("limit+1 결과가 오면 hasNext=true 와 nextCursor 가 발급된다.")
    void listCursor_LimitPlusOnePattern_HasNextTrueAndCursorIssued() {
        // Given — limit=2 호출인데 3건 반환 (= hasNext)
        Exam e1 = examWithId(101, proctorWithId(PROCTOR_ID), LocalDateTime.of(2026, 5, 1, 9, 0));
        Exam e2 = examWithId(102, proctorWithId(PROCTOR_ID), LocalDateTime.of(2026, 5, 2, 9, 0));
        Exam e3 = examWithId(103, proctorWithId(PROCTOR_ID), LocalDateTime.of(2026, 5, 3, 9, 0));
        given(examRepository.findCursor(eq(PROCTOR_ID), any(), eq(true), any(), any(), eq(false), eq(3)))
                .willReturn(List.of(e1, e2, e3));
        given(examStatusRepository.findLatestByExamIds(List.of(101, 102)))
                .willReturn(List.<Object[]>of(
                        new Object[]{101, ExamStatusCode.SCHEDULED.dbCode(), null},
                        new Object[]{102, ExamStatusCode.IN_PROGRESS.dbCode(), null}
                ));
        given(examineeRepository.countByExamIdsGroupByExamId(List.of(101, 102)))
                .willReturn(List.<Object[]>of(
                        new Object[]{101, 5L},
                        new Object[]{102, 4L}
                ));

        // When
        ExamResponseDto.ExamCursorList result =
                examService.listCursor(PROCTOR_ID, List.of(), null, 2);

        // Then
        assertThat(result.getItems()).hasSize(2);
        assertThat(result.isHasNext()).isTrue();
        assertThat(result.getNextCursor()).isNotBlank();
    }

    @Test
    @DisplayName("결과가 limit 이하면 hasNext=false 와 nextCursor=null 이 반환된다.")
    void listCursor_LastPage_HasNextFalse_NextCursorNull() {
        // Given — limit=5 인데 1건만 반환
        Exam e1 = examWithId(101, proctorWithId(PROCTOR_ID), LocalDateTime.of(2026, 5, 1, 9, 0));
        given(examRepository.findCursor(eq(PROCTOR_ID), any(), eq(true), any(), any(), eq(false), eq(6)))
                .willReturn(List.of(e1));
        given(examStatusRepository.findLatestByExamIds(List.of(101)))
                .willReturn(List.<Object[]>of(new Object[]{101, ExamStatusCode.SCHEDULED.dbCode(), null}));
        given(examineeRepository.countByExamIdsGroupByExamId(List.of(101)))
                .willReturn(List.<Object[]>of(new Object[]{101, 1L}));

        // When
        ExamResponseDto.ExamCursorList result =
                examService.listCursor(PROCTOR_ID, List.of(), null, 5);

        // Then
        assertThat(result.isHasNext()).isFalse();
        assertThat(result.getNextCursor()).isNull();
    }

    @Test
    @DisplayName("예정 그룹(SCHEDULED+IN_PROGRESS)은 directionAsc=true 로 repository 가 호출된다.")
    void listCursor_PendingGroup_DirectionAscTrue() {
        // Given
        given(examRepository.findCursor(eq(PROCTOR_ID), any(), eq(false), any(), any(), eq(true), eq(21)))
                .willReturn(List.of());

        // When
        examService.listCursor(PROCTOR_ID,
                List.of("SCHEDULED", "IN_PROGRESS"), null, 20);

        // Then
        verify(examRepository).findCursor(eq(PROCTOR_ID), any(), eq(false), any(), any(), eq(true), eq(21));
    }

    @Test
    @DisplayName("종료 그룹(COMPLETED+CANCELLED)은 directionAsc=false 로 repository 가 호출된다.")
    void listCursor_ClosedGroup_DirectionAscFalse() {
        // Given
        given(examRepository.findCursor(eq(PROCTOR_ID), any(), eq(false), any(), any(), eq(false), eq(21)))
                .willReturn(List.of());

        // When
        examService.listCursor(PROCTOR_ID,
                List.of("COMPLETED", "CANCELLED"), null, 20);

        // Then
        verify(examRepository).findCursor(eq(PROCTOR_ID), any(), eq(false), any(), any(), eq(false), eq(21));
    }

    @Test
    @DisplayName("cursor 변조/형식 오류 시 EXAM_INVALID_CURSOR 예외가 발생한다.")
    void listCursor_InvalidCursor_ThrowsEXAM_INVALID_CURSOR() {
        assertThatThrownBy(() -> examService.listCursor(PROCTOR_ID, List.of(), "garbage!!!", 20))
                .isInstanceOf(BusinessException.class)
                .extracting("errorCode").isEqualTo(ErrorCode.EXAM_INVALID_CURSOR);
    }

    @Test
    @DisplayName("알 수 없는 status 토큰이 들어오면 EXAM_INVALID_STATUS_CODE 예외가 발생한다.")
    void listCursor_InvalidStatusToken_ThrowsEXAM_INVALID_STATUS_CODE() {
        assertThatThrownBy(() ->
                examService.listCursor(PROCTOR_ID, List.of("SCHEDULED", "FOO"), null, 20))
                .isInstanceOf(BusinessException.class)
                .extracting("errorCode").isEqualTo(ErrorCode.EXAM_INVALID_STATUS_CODE);
    }

    @Test
    @DisplayName("status 가 comma 결합 문자열로 와도 분해되어 처리된다.")
    void listCursor_CommaSeparatedStatus_ParsedAndDirectionAsc() {
        // Given
        given(examRepository.findCursor(eq(PROCTOR_ID), any(), eq(false), any(), any(), eq(true), eq(21)))
                .willReturn(List.of());

        // When — "SCHEDULED,IN_PROGRESS" 한 토큰으로 와도 두 enum 으로 분해되어 ASC 정렬
        examService.listCursor(PROCTOR_ID, List.of("SCHEDULED,IN_PROGRESS"), null, 20);

        // Then
        verify(examRepository).findCursor(eq(PROCTOR_ID), any(), eq(false), any(), any(), eq(true), eq(21));
    }

    // ============================================================ dashboard (작업 C)

    @Test
    @DisplayName("dashboard: 정상 — examineeCounts (응시자 latest 상태별) + detectionCounts 집계.")
    void dashboard_Success() {
        // Given
        Proctor proctor = proctorWithId(PROCTOR_ID);
        Exam exam = examWithId(EXAM_ID, proctor, LocalDateTime.of(2026, 4, 28, 14, 0));
        given(examRepository.findByIdAndDeletedFalse(EXAM_ID)).willReturn(Optional.of(exam));
        given(examStatusRepository.findTopByExamIdOrderByChangedAtDescIdDesc(EXAM_ID))
                .willReturn(Optional.of(statusOf(exam, ExamStatusCode.IN_PROGRESS.dbCode())));

        given(examineeRepository.countByExamIdAndDeletedFalse(EXAM_ID)).willReturn(48L);
        // 응시자 latest 상태 — REGISTERED=1, CONNECTED=45 (나머지 2명은 이력 없거나 통계 누락 — 본 테스트에선 stub 0)
        given(examineeStatusRepository.countLatestStatusByExamId(EXAM_ID)).willReturn(List.<Object[]>of(
                new Object[]{ExamineeStatusCode.REGISTERED.dbCode(), 1L},
                new Object[]{ExamineeStatusCode.CONNECTED.dbCode(), 45L}
        ));

        // detection_type — CHEATING=3, SUSPICIOUS=4
        given(detectionLogRepository.countByDetectionTypeForExam(EXAM_ID)).willReturn(List.<Object[]>of(
                new Object[]{"CHEATING", 3L},
                new Object[]{"SUSPICIOUS", 4L}
        ));
        // verdict — pending=5, confirmed=1, falsePositive=1
        given(detectionLogRepository.countByVerdictForExam(EXAM_ID))
                .willReturn(new Object[]{5L, 1L, 1L});

        // device DEV_DIS 카운트 — 2명 연결 끊김
        given(deviceService.countDisconnectedByExamId(EXAM_ID)).willReturn(2L);

        // When
        ExamResponseDto.Dashboard resp = examService.dashboard(PROCTOR_ID, EXAM_ID);

        // Then
        assertThat(resp.getExam().getExamId()).isEqualTo(EXAM_ID);
        assertThat(resp.getExam().getCurrentStatus()).isEqualTo("IN_PROGRESS");
        assertThat(resp.getExamineeCounts().getTotal()).isEqualTo(48L);
        assertThat(resp.getExamineeCounts().getRegistered()).isEqualTo(1L);
        assertThat(resp.getExamineeCounts().getConnected()).isEqualTo(45L);
        assertThat(resp.getExamineeCounts().getCompleted()).isEqualTo(0L);
        assertThat(resp.getExamineeCounts().getAbsent()).isEqualTo(0L);
        // device 도메인 연동 — DEV_DIS 실값
        assertThat(resp.getExamineeCounts().getDisconnected()).isEqualTo(2L);
        assertThat(resp.getDetectionCounts().getTotal()).isEqualTo(7L);
        assertThat(resp.getDetectionCounts().getCheating()).isEqualTo(3L);
        assertThat(resp.getDetectionCounts().getSuspicious()).isEqualTo(4L);
        assertThat(resp.getDetectionCounts().getPending()).isEqualTo(5L);
        assertThat(resp.getDetectionCounts().getConfirmed()).isEqualTo(1L);
        assertThat(resp.getDetectionCounts().getFalsePositive()).isEqualTo(1L);
    }

    @Test
    @DisplayName("dashboard: 타 감독관 시험 → EXAM_NOT_FOUND.")
    void dashboard_OtherProctor_ReturnsExamNotFound() {
        Proctor otherProctor = proctorWithId(OTHER_PROCTOR_ID);
        Exam exam = examWithId(EXAM_ID, otherProctor, LocalDateTime.of(2026, 4, 28, 14, 0));
        given(examRepository.findByIdAndDeletedFalse(EXAM_ID)).willReturn(Optional.of(exam));

        assertThatThrownBy(() -> examService.dashboard(PROCTOR_ID, EXAM_ID))
                .isInstanceOf(BusinessException.class)
                .extracting("errorCode").isEqualTo(ErrorCode.EXAM_NOT_FOUND);
    }

    // ============================================================ helpers

    private static Examinee examineeWithId(Integer id, Exam exam) {
        Examinee examinee = Examinee.builder()
                .exam(exam)
                .name("응시자" + id)
                .email("e" + id + "@anvi.io")
                .pinCode("00000" + id)  // CHAR(6) — 6자리 (id=1이면 "000001")
                .build();
        setId(examinee, "id", id);
        return examinee;
    }

    private static Proctor proctorWithId(Integer id) {
        Proctor proctor = Proctor.builder()
                .email("p" + id + "@anvi.io")
                .password("hash")
                .name("이름")
                .phone("01000000000")
                .organization("SSAFY")
                .build();
        setId(proctor, "id", id);
        return proctor;
    }

    private static Exam examWithId(Integer id, Proctor proctor) {
        return examWithId(id, proctor, LocalDateTime.of(2026, 5, 1, 9, 0));
    }

    /**
     * scheduledStart 를 명시적으로 지정 가능한 변형 — 달력/cursor 테스트용.
     */
    private static Exam examWithId(Integer id, Proctor proctor, LocalDateTime scheduledStart) {
        Exam exam = Exam.builder()
                .proctor(proctor)
                .title("기존 제목")
                .description("설명")
                .accessUrl("uuid-token")
                .scheduledStart(scheduledStart)
                .scheduledEnd(scheduledStart.plusHours(2))
                .maxExaminees((short) 100)
                .build();
        setId(exam, "id", id);
        return exam;
    }

    private static ExamStatus statusOf(Exam exam, String code) {
        return ExamStatus.of(exam, code);
    }

    private static ExamRequestDto.Create createRequest(String title, LocalDateTime start, LocalDateTime end) {
        ExamRequestDto.Create r = new ExamRequestDto.Create();
        setId(r, "title", title);
        setId(r, "scheduledStart", start);
        setId(r, "scheduledEnd", end);
        setId(r, "maxExaminees", (short) 100);
        return r;
    }

    private static ExamRequestDto.Update updateRequest(String title, LocalDateTime start, LocalDateTime end) {
        ExamRequestDto.Update r = new ExamRequestDto.Update();
        if (title != null) setId(r, "title", title);
        if (start != null) setId(r, "scheduledStart", start);
        if (end != null) setId(r, "scheduledEnd", end);
        return r;
    }

    private static ExamRequestDto.ChangeStatus changeStatusRequest(String code) {
        ExamRequestDto.ChangeStatus r = new ExamRequestDto.ChangeStatus();
        setId(r, "code", code);
        return r;
    }

    /**
     * 엔티티/DTO의 private 필드를 reflection 으로 세팅. JPA가 채워주는 PK 등을 단위 테스트에서 흉내내기 위함.
     */
    private static void setId(Object target, String fieldName, Object value) {
        try {
            Field f = findField(target.getClass(), fieldName);
            f.setAccessible(true);
            f.set(target, value);
        } catch (Exception e) {
            throw new IllegalStateException("Failed to set " + fieldName, e);
        }
    }

    private static Field findField(Class<?> clazz, String name) throws NoSuchFieldException {
        Class<?> c = clazz;
        while (c != null && c != Object.class) {
            try {
                return c.getDeclaredField(name);
            } catch (NoSuchFieldException e) {
                c = c.getSuperclass();
            }
        }
        throw new NoSuchFieldException(name);
    }
}
