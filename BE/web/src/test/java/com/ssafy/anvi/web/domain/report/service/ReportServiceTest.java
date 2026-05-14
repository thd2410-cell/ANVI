package com.ssafy.anvi.web.domain.report.service;

import com.ssafy.anvi.web.domain.detection.entity.DetectionLog;
import com.ssafy.anvi.web.domain.detection.repository.DetectionLogRepository;
import com.ssafy.anvi.web.domain.detection.type.DetectionType;
import com.ssafy.anvi.web.domain.exam.entity.Exam;
import com.ssafy.anvi.web.domain.exam.entity.ExamStatus;
import com.ssafy.anvi.web.domain.exam.event.ExamCompletedEvent;
import com.ssafy.anvi.web.domain.exam.repository.ExamRepository;
import com.ssafy.anvi.web.domain.exam.repository.ExamStatusRepository;
import com.ssafy.anvi.web.domain.exam.type.ExamStatusCode;
import com.ssafy.anvi.web.domain.examinee.entity.Examinee;
import com.ssafy.anvi.web.domain.examinee.repository.ExamineeRepository;
import com.ssafy.anvi.web.domain.proctor.entity.Proctor;
import com.ssafy.anvi.web.domain.report.dto.ReportResponseDto;
import com.ssafy.anvi.web.global.exception.BusinessException;
import com.ssafy.anvi.web.global.exception.ErrorCode;
import com.ssafy.anvi.web.global.mail.ExamineeReportMail;
import com.ssafy.anvi.web.global.mail.ReportMailDispatcher;
import com.ssafy.anvi.web.global.s3.S3ImageDownloader;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;

/**
 * ReportService 의 dispatch (수동 호출) + onExamCompleted (자동 listener) 동작 검증.
 */
@ExtendWith(MockitoExtension.class)
class ReportServiceTest {

    @Mock private ExamRepository examRepository;
    @Mock private ExamStatusRepository examStatusRepository;
    @Mock private ExamineeRepository examineeRepository;
    @Mock private DetectionLogRepository detectionLogRepository;
    @Mock private ExamineeReportRenderer examineeReportRenderer;
    @Mock private ReportMailDispatcher reportMailDispatcher;
    @Mock private S3ImageDownloader s3ImageDownloader;

    @InjectMocks
    private ReportService reportService;

    private static final Integer PROCTOR_ID = 1;
    private static final Integer OTHER_PROCTOR_ID = 99;
    private static final Integer EXAM_ID = 10;
    private static final byte[] FAKE_PDF = new byte[]{0x25, 0x50, 0x44, 0x46}; // %PDF

    // ============================================================ dispatch (수동)

    @Test
    @DisplayName("dispatch: COMPLETED + 응시자 N명 모두 CONFIRMED 감지 보유 → dispatchedCount=N + dispatch N회 호출.")
    void dispatch_Success() {
        Exam exam = examWithProctor(PROCTOR_ID);
        given(examRepository.findByIdAndDeletedFalse(EXAM_ID)).willReturn(Optional.of(exam));
        given(examStatusRepository.findTopByExamIdOrderByChangedAtDescIdDesc(EXAM_ID))
                .willReturn(Optional.of(examStatusRow(exam, ExamStatusCode.COMPLETED.dbCode())));

        Examinee e1 = examineeRowOnly(101, exam);
        Examinee e2 = examineeRowOnly(102, exam);
        given(examineeRepository.findByExamIdAndDeletedFalse(EXAM_ID, Pageable.unpaged()))
                .willReturn(new PageImpl<>(List.of(e1, e2), Pageable.unpaged(), 2));

        // 모든 응시자가 CONFIRMED 감지 1건 이상 보유 — non-empty list 반환
        given(detectionLogRepository
                .findByExamineeIdInAndVerdictTrueAndDeletedFalseOrderByExamineeIdAscDetectedAtAsc(List.of(101, 102)))
                .willReturn(List.of(detectionLogRow(e1), detectionLogRow(e2)));

        given(examineeReportRenderer.render(any())).willReturn(FAKE_PDF);

        ReportResponseDto.Dispatched resp = reportService.dispatch(PROCTOR_ID, EXAM_ID);

        assertThat(resp.getExamId()).isEqualTo(EXAM_ID);
        assertThat(resp.getDispatchedCount()).isEqualTo(2);
        assertThat(resp.getStartedAt()).isNotNull();
        verify(reportMailDispatcher, times(2)).dispatch(any(ExamineeReportMail.class));
    }

    @Test
    @DisplayName("dispatch: 응시자 일부는 CONFIRMED 0건 → 그 응시자는 skip + dispatchedCount 미포함.")
    void dispatch_SkipsExamineesWithNoConfirmed() {
        Exam exam = examWithProctor(PROCTOR_ID);
        given(examRepository.findByIdAndDeletedFalse(EXAM_ID)).willReturn(Optional.of(exam));
        given(examStatusRepository.findTopByExamIdOrderByChangedAtDescIdDesc(EXAM_ID))
                .willReturn(Optional.of(examStatusRow(exam, ExamStatusCode.COMPLETED.dbCode())));

        Examinee e1 = examineeRowOnly(101, exam);
        Examinee e2 = examineeRowOnly(102, exam);
        Examinee e3 = examineeRowOnly(103, exam);
        given(examineeRepository.findByExamIdAndDeletedFalse(EXAM_ID, Pageable.unpaged()))
                .willReturn(new PageImpl<>(List.of(e1, e2, e3), Pageable.unpaged(), 3));

        // 101 / 103 만 CONFIRMED 감지 보유 — 102 는 빈 리스트
        given(detectionLogRepository
                .findByExamineeIdInAndVerdictTrueAndDeletedFalseOrderByExamineeIdAscDetectedAtAsc(List.of(101, 102, 103)))
                .willReturn(List.of(detectionLogRow(e1), detectionLogRow(e3)));

        given(examineeReportRenderer.render(any())).willReturn(FAKE_PDF);

        ReportResponseDto.Dispatched resp = reportService.dispatch(PROCTOR_ID, EXAM_ID);

        assertThat(resp.getDispatchedCount()).isEqualTo(2); // 101, 103 만
        verify(reportMailDispatcher, times(2)).dispatch(any(ExamineeReportMail.class));
    }

    @Test
    @DisplayName("dispatch: 시험이 COMPLETED 가 아니면 REPORT-001.")
    void dispatch_NotCompleted_ReturnsReport001() {
        Exam exam = examWithProctor(PROCTOR_ID);
        given(examRepository.findByIdAndDeletedFalse(EXAM_ID)).willReturn(Optional.of(exam));
        given(examStatusRepository.findTopByExamIdOrderByChangedAtDescIdDesc(EXAM_ID))
                .willReturn(Optional.of(examStatusRow(exam, ExamStatusCode.IN_PROGRESS.dbCode())));

        assertThatThrownBy(() -> reportService.dispatch(PROCTOR_ID, EXAM_ID))
                .isInstanceOf(BusinessException.class)
                .extracting("errorCode").isEqualTo(ErrorCode.REPORT_EXAM_NOT_COMPLETED);
        verify(reportMailDispatcher, never()).dispatch(any());
    }

    @Test
    @DisplayName("dispatch: 시험 미존재면 EXAM-001.")
    void dispatch_ExamNotFound_ReturnsExam001() {
        given(examRepository.findByIdAndDeletedFalse(EXAM_ID)).willReturn(Optional.empty());

        assertThatThrownBy(() -> reportService.dispatch(PROCTOR_ID, EXAM_ID))
                .isInstanceOf(BusinessException.class)
                .extracting("errorCode").isEqualTo(ErrorCode.EXAM_NOT_FOUND);
    }

    @Test
    @DisplayName("dispatch: 타 감독관 시험이면 EXAM-001 (NOT_FOUND 통일).")
    void dispatch_OtherProctor_ReturnsExam001() {
        Exam exam = examWithProctor(OTHER_PROCTOR_ID);
        given(examRepository.findByIdAndDeletedFalse(EXAM_ID)).willReturn(Optional.of(exam));

        assertThatThrownBy(() -> reportService.dispatch(PROCTOR_ID, EXAM_ID))
                .isInstanceOf(BusinessException.class)
                .extracting("errorCode").isEqualTo(ErrorCode.EXAM_NOT_FOUND);
    }

    @Test
    @DisplayName("dispatch: 응시자 0명이면 REPORT-002.")
    void dispatch_NoExaminees_ReturnsReport002() {
        Exam exam = examWithProctor(PROCTOR_ID);
        given(examRepository.findByIdAndDeletedFalse(EXAM_ID)).willReturn(Optional.of(exam));
        given(examStatusRepository.findTopByExamIdOrderByChangedAtDescIdDesc(EXAM_ID))
                .willReturn(Optional.of(examStatusRow(exam, ExamStatusCode.COMPLETED.dbCode())));
        given(examineeRepository.findByExamIdAndDeletedFalse(EXAM_ID, Pageable.unpaged()))
                .willReturn(new PageImpl<>(List.of(), Pageable.unpaged(), 0));

        assertThatThrownBy(() -> reportService.dispatch(PROCTOR_ID, EXAM_ID))
                .isInstanceOf(BusinessException.class)
                .extracting("errorCode").isEqualTo(ErrorCode.REPORT_NO_EXAMINEES);
        verify(reportMailDispatcher, never()).dispatch(any());
    }

    @Test
    @DisplayName("dispatch: 응시자 1명의 PDF 생성 실패 → 그 1명만 swallow + log, 나머지는 정상 발송.")
    void dispatch_PartialPdfFail_OthersSucceed() {
        Exam exam = examWithProctor(PROCTOR_ID);
        given(examRepository.findByIdAndDeletedFalse(EXAM_ID)).willReturn(Optional.of(exam));
        given(examStatusRepository.findTopByExamIdOrderByChangedAtDescIdDesc(EXAM_ID))
                .willReturn(Optional.of(examStatusRow(exam, ExamStatusCode.COMPLETED.dbCode())));

        Examinee e1 = examineeRowOnly(101, exam);
        Examinee e2 = examineeRowOnly(102, exam);
        Examinee e3 = examineeRowOnly(103, exam);
        given(examineeRepository.findByExamIdAndDeletedFalse(EXAM_ID, Pageable.unpaged()))
                .willReturn(new PageImpl<>(List.of(e1, e2, e3), Pageable.unpaged(), 3));

        given(detectionLogRepository
                .findByExamineeIdInAndVerdictTrueAndDeletedFalseOrderByExamineeIdAscDetectedAtAsc(List.of(101, 102, 103)))
                .willReturn(List.of(detectionLogRow(e1), detectionLogRow(e2), detectionLogRow(e3)));

        // e2 의 PDF 생성만 실패. e1 / e3 는 정상.
        given(examineeReportRenderer.render(any()))
                .willAnswer(inv -> {
                    ExamineeReportContext ctx = inv.getArgument(0);
                    if (ctx.examineeId() == 102) {
                        throw new IllegalStateException("simulated PDF render fail");
                    }
                    return FAKE_PDF;
                });

        ReportResponseDto.Dispatched resp = reportService.dispatch(PROCTOR_ID, EXAM_ID);

        assertThat(resp.getDispatchedCount()).isEqualTo(2); // e1, e3 만 성공
        verify(reportMailDispatcher, times(2)).dispatch(any(ExamineeReportMail.class));
    }

    @Test
    @DisplayName("dispatch: batch 조회 실패 시 응시자별 단건 조회 fallback 으로 계속 발송한다.")
    void dispatch_BatchFetchFails_FallbackToPerExamineeLookup() {
        Exam exam = examWithProctor(PROCTOR_ID);
        given(examRepository.findByIdAndDeletedFalse(EXAM_ID)).willReturn(Optional.of(exam));
        given(examStatusRepository.findTopByExamIdOrderByChangedAtDescIdDesc(EXAM_ID))
                .willReturn(Optional.of(examStatusRow(exam, ExamStatusCode.COMPLETED.dbCode())));

        Examinee e1 = examineeRowOnly(101, exam);
        Examinee e2 = examineeRowOnly(102, exam);
        given(examineeRepository.findByExamIdAndDeletedFalse(EXAM_ID, Pageable.unpaged()))
                .willReturn(new PageImpl<>(List.of(e1, e2), Pageable.unpaged(), 2));

        given(detectionLogRepository
                .findByExamineeIdInAndVerdictTrueAndDeletedFalseOrderByExamineeIdAscDetectedAtAsc(List.of(101, 102)))
                .willThrow(new RuntimeException("batch fail"));
        given(detectionLogRepository
                .findByExamineeIdAndVerdictTrueAndDeletedFalseOrderByDetectedAtAsc(101))
                .willReturn(List.of(detectionLogRow(e1)));
        given(detectionLogRepository
                .findByExamineeIdAndVerdictTrueAndDeletedFalseOrderByDetectedAtAsc(102))
                .willReturn(List.of());

        given(examineeReportRenderer.render(any())).willReturn(FAKE_PDF);

        ReportResponseDto.Dispatched resp = reportService.dispatch(PROCTOR_ID, EXAM_ID);

        assertThat(resp.getDispatchedCount()).isEqualTo(1);
        verify(reportMailDispatcher, times(1)).dispatch(any(ExamineeReportMail.class));
    }

    // ============================================================ onExamCompleted (자동)

    @Test
    @DisplayName("onExamCompleted: 정상 — 응시자 N명에게 dispatch 호출.")
    void onExamCompleted_Success() {
        Exam exam = examWithProctor(PROCTOR_ID);
        given(examRepository.findByIdAndDeletedFalse(EXAM_ID)).willReturn(Optional.of(exam));

        Examinee e1 = examineeRowOnly(101, exam);
        given(examineeRepository.findByExamIdAndDeletedFalse(EXAM_ID, Pageable.unpaged()))
                .willReturn(new PageImpl<>(List.of(e1), Pageable.unpaged(), 1));

        given(detectionLogRepository
                .findByExamineeIdInAndVerdictTrueAndDeletedFalseOrderByExamineeIdAscDetectedAtAsc(List.of(101)))
                .willReturn(List.of(detectionLogRow(e1)));
        given(examineeReportRenderer.render(any())).willReturn(FAKE_PDF);

        ExamCompletedEvent event = new ExamCompletedEvent(EXAM_ID);
        reportService.onExamCompleted(event);

        ArgumentCaptor<ExamineeReportMail> captor = ArgumentCaptor.forClass(ExamineeReportMail.class);
        verify(reportMailDispatcher, times(1)).dispatch(captor.capture());
        assertThat(captor.getValue().to()).isEqualTo("101@s.com");
    }

    @Test
    @DisplayName("onExamCompleted: 시험 미존재 → 조용히 종료, dispatch 호출 없음.")
    void onExamCompleted_ExamNotFound_SilentReturn() {
        given(examRepository.findByIdAndDeletedFalse(EXAM_ID)).willReturn(Optional.empty());

        ExamCompletedEvent event = new ExamCompletedEvent(EXAM_ID);
        reportService.onExamCompleted(event);

        verify(reportMailDispatcher, never()).dispatch(any());
    }

    @Test
    @DisplayName("onExamCompleted: 응시자 0명이면 REPORT-002 throw 안 함 (자동 trigger 는 swallow).")
    void onExamCompleted_NoExaminees_NoThrow() {
        Exam exam = examWithProctor(PROCTOR_ID);
        given(examRepository.findByIdAndDeletedFalse(EXAM_ID)).willReturn(Optional.of(exam));
        given(examineeRepository.findByExamIdAndDeletedFalse(EXAM_ID, Pageable.unpaged()))
                .willReturn(new PageImpl<>(List.of(), Pageable.unpaged(), 0));

        ExamCompletedEvent event = new ExamCompletedEvent(EXAM_ID);
        reportService.onExamCompleted(event); // throw 없어야 함

        verify(reportMailDispatcher, never()).dispatch(any());
    }

    // ==================================================================== fixtures

    private static Exam examWithProctor(Integer proctorId) {
        Proctor proctor = Proctor.builder()
                .email("p@s.com")
                .password("$2a$10$xxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxx")
                .name("감독")
                .build();
        ReflectionTestUtils.setField(proctor, "id", proctorId);

        Exam exam = Exam.builder()
                .proctor(proctor)
                .title("중간고사")
                .scheduledStart(LocalDateTime.of(2026, 5, 1, 9, 0))
                .scheduledEnd(LocalDateTime.of(2026, 5, 1, 11, 0))
                .maxExaminees((short) 100)
                .build();
        ReflectionTestUtils.setField(exam, "id", EXAM_ID);
        return exam;
    }

    private static Examinee examineeRowOnly(Integer id, Exam exam) {
        Examinee e = Examinee.builder()
                .exam(exam).name("응시자" + id).email(id + "@s.com").pinCode("000000")
                .build();
        ReflectionTestUtils.setField(e, "id", id);
        return e;
    }

    private static ExamStatus examStatusRow(Exam exam, String code) {
        return ExamStatus.of(exam, code);
    }

    /**
     * CONFIRMED 감지 로그 1건 — buildContext 가 detections 빈/비빈 분기로 사용.
     * 본 테스트들은 List 의 비-empty 여부만 보면 충분하므로 entity 자체 내용은 크게 중요치 않다.
     */
    private static DetectionLog detectionLogRow(Examinee examinee) {
        DetectionLog log = DetectionLog.builder()
                .examinee(examinee)
                .detectionType(DetectionType.CHEATING)
                .vlmScenario("PHN_001")
                .detectedAt(LocalDateTime.of(2026, 5, 1, 10, 0))
                .build();
        ReflectionTestUtils.setField(log, "id", 1001);
        ReflectionTestUtils.setField(log, "verdict", Boolean.TRUE);
        return log;
    }
}
