package com.ssafy.anvi.web.domain.report.service;

import com.ssafy.anvi.web.domain.exam.event.ExamCompletedEvent;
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

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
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

    @Mock private ReportReadService reportReadService;
    @Mock private ExamineeReportRenderer examineeReportRenderer;
    @Mock private ReportMailDispatcher reportMailDispatcher;
    @Mock private S3ImageDownloader s3ImageDownloader;

    @InjectMocks
    private ReportService reportService;

    private static final Integer PROCTOR_ID = 1;
    private static final Integer EXAM_ID = 10;
    private static final byte[] FAKE_PDF = new byte[]{0x25, 0x50, 0x44, 0x46}; // %PDF

    // ============================================================ dispatch (수동)

    @Test
    @DisplayName("dispatch: COMPLETED + 응시자 N명 모두 CONFIRMED 감지 보유 → dispatchedCount=N + dispatch N회 호출.")
    void dispatch_Success() {
        ReportDispatchSnapshot snapshot = snapshot(examinee(101), examinee(102));
        given(reportReadService.loadManualDispatchSnapshot(PROCTOR_ID, EXAM_ID)).willReturn(snapshot);
        given(reportReadService.findConfirmedDetectionsByExaminees(List.of(101, 102)))
                .willReturn(Map.of(
                        101, List.of(detection(101)),
                        102, List.of(detection(102))
                ));
        given(s3ImageDownloader.download(any())).willReturn(Optional.empty());
        given(examineeReportRenderer.render(any())).willReturn(FAKE_PDF);

        ReportResponseDto.Dispatched resp = reportService.dispatch(PROCTOR_ID, EXAM_ID);

        assertThat(resp.getExamId()).isEqualTo(EXAM_ID);
        assertThat(resp.getDispatchedCount()).isEqualTo(2);
        assertThat(resp.getStartedAt()).isNotNull();

        ArgumentCaptor<ExamineeReportMail> captor = ArgumentCaptor.forClass(ExamineeReportMail.class);
        verify(reportMailDispatcher, times(2)).dispatch(captor.capture());
        assertThat(captor.getAllValues()).extracting(ExamineeReportMail::to)
                .containsExactly("101@s.com", "102@s.com");
        assertThat(captor.getAllValues().get(0).pdfFileName())
                .isEqualTo("중간고사(20260501) 부정행위 리포트.pdf");
    }

    @Test
    @DisplayName("dispatch: 응시자 일부는 CONFIRMED 0건 → 그 응시자는 skip + dispatchedCount 미포함.")
    void dispatch_SkipsExamineesWithNoConfirmed() {
        ReportDispatchSnapshot snapshot = snapshot(examinee(101), examinee(102), examinee(103));
        given(reportReadService.loadManualDispatchSnapshot(PROCTOR_ID, EXAM_ID)).willReturn(snapshot);
        given(reportReadService.findConfirmedDetectionsByExaminees(List.of(101, 102, 103)))
                .willReturn(Map.of(
                        101, List.of(detection(101)),
                        103, List.of(detection(103))
                ));
        given(s3ImageDownloader.download(any())).willReturn(Optional.empty());
        given(examineeReportRenderer.render(any())).willReturn(FAKE_PDF);

        ReportResponseDto.Dispatched resp = reportService.dispatch(PROCTOR_ID, EXAM_ID);

        assertThat(resp.getDispatchedCount()).isEqualTo(2); // 101, 103 만
        verify(reportMailDispatcher, times(2)).dispatch(any(ExamineeReportMail.class));
    }

    @Test
    @DisplayName("dispatch: 시험이 COMPLETED 가 아니면 REPORT-001.")
    void dispatch_NotCompleted_ReturnsReport001() {
        given(reportReadService.loadManualDispatchSnapshot(PROCTOR_ID, EXAM_ID))
                .willThrow(new BusinessException(ErrorCode.REPORT_EXAM_NOT_COMPLETED));

        assertThatThrownBy(() -> reportService.dispatch(PROCTOR_ID, EXAM_ID))
                .isInstanceOf(BusinessException.class)
                .extracting("errorCode").isEqualTo(ErrorCode.REPORT_EXAM_NOT_COMPLETED);
        verify(reportMailDispatcher, never()).dispatch(any());
    }

    @Test
    @DisplayName("dispatch: 시험 미존재면 EXAM-001.")
    void dispatch_ExamNotFound_ReturnsExam001() {
        given(reportReadService.loadManualDispatchSnapshot(PROCTOR_ID, EXAM_ID))
                .willThrow(new BusinessException(ErrorCode.EXAM_NOT_FOUND));

        assertThatThrownBy(() -> reportService.dispatch(PROCTOR_ID, EXAM_ID))
                .isInstanceOf(BusinessException.class)
                .extracting("errorCode").isEqualTo(ErrorCode.EXAM_NOT_FOUND);
    }

    @Test
    @DisplayName("dispatch: 응시자 0명이면 REPORT-002.")
    void dispatch_NoExaminees_ReturnsReport002() {
        given(reportReadService.loadManualDispatchSnapshot(PROCTOR_ID, EXAM_ID))
                .willThrow(new BusinessException(ErrorCode.REPORT_NO_EXAMINEES));

        assertThatThrownBy(() -> reportService.dispatch(PROCTOR_ID, EXAM_ID))
                .isInstanceOf(BusinessException.class)
                .extracting("errorCode").isEqualTo(ErrorCode.REPORT_NO_EXAMINEES);
        verify(reportMailDispatcher, never()).dispatch(any());
    }

    @Test
    @DisplayName("dispatch: 응시자 1명의 PDF 생성 실패 → 그 1명만 swallow + log, 나머지는 정상 발송.")
    void dispatch_PartialPdfFail_OthersSucceed() {
        ReportDispatchSnapshot snapshot = snapshot(examinee(101), examinee(102), examinee(103));
        given(reportReadService.loadManualDispatchSnapshot(PROCTOR_ID, EXAM_ID)).willReturn(snapshot);
        given(reportReadService.findConfirmedDetectionsByExaminees(List.of(101, 102, 103)))
                .willReturn(Map.of(
                        101, List.of(detection(101)),
                        102, List.of(detection(102)),
                        103, List.of(detection(103))
                ));
        given(s3ImageDownloader.download(any())).willReturn(Optional.empty());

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
        ReportDispatchSnapshot snapshot = snapshot(examinee(101), examinee(102));
        given(reportReadService.loadManualDispatchSnapshot(PROCTOR_ID, EXAM_ID)).willReturn(snapshot);
        given(reportReadService.findConfirmedDetectionsByExaminees(List.of(101, 102)))
                .willThrow(new RuntimeException("batch fail"));
        given(reportReadService.findConfirmedDetectionsByExaminee(101))
                .willReturn(List.of(detection(101)));
        given(reportReadService.findConfirmedDetectionsByExaminee(102))
                .willReturn(List.of());
        given(s3ImageDownloader.download(any())).willReturn(Optional.empty());
        given(examineeReportRenderer.render(any())).willReturn(FAKE_PDF);

        ReportResponseDto.Dispatched resp = reportService.dispatch(PROCTOR_ID, EXAM_ID);

        assertThat(resp.getDispatchedCount()).isEqualTo(1);
        verify(reportMailDispatcher, times(1)).dispatch(any(ExamineeReportMail.class));
    }

    @Test
    @DisplayName("dispatch: fallback 중 응시자 1명 조회 실패 → 그 1명만 실패하고 나머지는 정상 발송.")
    void dispatch_FallbackOneExamineeLookupFails_OthersSucceed() {
        ReportDispatchSnapshot snapshot = snapshot(examinee(101), examinee(102), examinee(103));
        given(reportReadService.loadManualDispatchSnapshot(PROCTOR_ID, EXAM_ID)).willReturn(snapshot);
        given(reportReadService.findConfirmedDetectionsByExaminees(List.of(101, 102, 103)))
                .willThrow(new RuntimeException("batch fail"));
        given(reportReadService.findConfirmedDetectionsByExaminee(101))
                .willReturn(List.of(detection(101)));
        given(reportReadService.findConfirmedDetectionsByExaminee(102))
                .willThrow(new RuntimeException("single fail"));
        given(reportReadService.findConfirmedDetectionsByExaminee(103))
                .willReturn(List.of(detection(103)));
        given(s3ImageDownloader.download(any())).willReturn(Optional.empty());
        given(examineeReportRenderer.render(any())).willReturn(FAKE_PDF);

        ReportResponseDto.Dispatched resp = reportService.dispatch(PROCTOR_ID, EXAM_ID);

        assertThat(resp.getDispatchedCount()).isEqualTo(2);
        verify(reportMailDispatcher, times(2)).dispatch(any(ExamineeReportMail.class));
    }

    // ============================================================ onExamCompleted (자동)

    @Test
    @DisplayName("onExamCompleted: 정상 — 응시자 N명에게 dispatch 호출.")
    void onExamCompleted_Success() {
        ReportDispatchSnapshot snapshot = snapshot(examinee(101));
        given(reportReadService.loadAutoDispatchSnapshot(EXAM_ID)).willReturn(Optional.of(snapshot));
        given(reportReadService.findConfirmedDetectionsByExaminees(List.of(101)))
                .willReturn(Map.of(101, List.of(detection(101))));
        given(s3ImageDownloader.download(any())).willReturn(Optional.empty());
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
        given(reportReadService.loadAutoDispatchSnapshot(EXAM_ID)).willReturn(Optional.empty());

        ExamCompletedEvent event = new ExamCompletedEvent(EXAM_ID);
        reportService.onExamCompleted(event);

        verify(reportMailDispatcher, never()).dispatch(any());
    }

    @Test
    @DisplayName("onExamCompleted: 응시자 0명이면 REPORT-002 throw 안 함 (자동 trigger 는 swallow).")
    void onExamCompleted_NoExaminees_NoThrow() {
        given(reportReadService.loadAutoDispatchSnapshot(EXAM_ID)).willReturn(Optional.of(snapshot()));

        ExamCompletedEvent event = new ExamCompletedEvent(EXAM_ID);
        reportService.onExamCompleted(event); // throw 없어야 함

        verify(reportMailDispatcher, never()).dispatch(any());
    }

    // ==================================================================== fixtures

    private static ReportDispatchSnapshot snapshot(ReportDispatchSnapshot.ExamineeSnapshot... examinees) {
        return new ReportDispatchSnapshot(
                EXAM_ID,
                "중간고사",
                LocalDateTime.of(2026, 5, 1, 9, 0),
                LocalDateTime.of(2026, 5, 1, 11, 0),
                "감독",
                "p@s.com",
                null,
                List.of(examinees)
        );
    }

    private static ReportDispatchSnapshot.ExamineeSnapshot examinee(Integer id) {
        return new ReportDispatchSnapshot.ExamineeSnapshot(id, "응시자" + id, id + "@s.com");
    }

    private static ReportDispatchSnapshot.DetectionSnapshot detection(Integer examineeId) {
        return new ReportDispatchSnapshot.DetectionSnapshot(
                examineeId,
                1000 + examineeId,
                "응시자가 스마트폰을 조작하고 있습니다.",
                "detections/exam10_" + examineeId + ".jpg",
                LocalDateTime.of(2026, 5, 1, 10, 0)
        );
    }
}
