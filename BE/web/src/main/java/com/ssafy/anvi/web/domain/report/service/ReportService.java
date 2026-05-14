package com.ssafy.anvi.web.domain.report.service;

import com.ssafy.anvi.web.domain.exam.event.ExamCompletedEvent;
import com.ssafy.anvi.web.domain.report.dto.ReportResponseDto;
import com.ssafy.anvi.web.global.mail.ExamineeReportMail;
import com.ssafy.anvi.web.global.mail.ReportMailDispatcher;
import com.ssafy.anvi.web.global.s3.S3ImageDownloader;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * 응시자별 PDF 리포트 일괄 발송 도메인 서비스.
 * 수동 호출은 dispatch, 자동 trigger 는 ExamCompletedEvent listener (AFTER_COMMIT) 가 받는다.
 * 자동 1회 + 감독관 수동 N회 모두 정상 동작 — 동일 응시자에게 중복 발송될 수 있다 (멱등성 책임은 호출자).
 * 응시자 1명 단위로 try/catch — 1건 실패가 전체 발송을 막지 않는다.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ReportService {

    private final ReportReadService reportReadService;
    private final ExamineeReportRenderer examineeReportRenderer;
    private final ReportMailDispatcher reportMailDispatcher;
    private final S3ImageDownloader s3ImageDownloader;

    private static final DateTimeFormatter FILENAME_DATE_FMT = DateTimeFormatter.ofPattern("yyyyMMdd");

    // ============================================================ 수동 호출 — POST /report

    /**
     * 감독관이 직접 호출하는 수동 일괄 발송.
     * 시험이 COMPLETED 상태가 아니면 REPORT-001, 응시자 0명이면 REPORT-002.
     */
    public ReportResponseDto.Dispatched dispatch(Integer proctorId, Integer examId) {
        ReportDispatchSnapshot snapshot = reportReadService.loadManualDispatchSnapshot(proctorId, examId);
        return triggerInternal(snapshot);
    }

    // ============================================================ 자동 호출 — listener

    /**
     * EXM_CMP 전이 트랜잭션 커밋 후 자동 발송.
     * 시험 미존재 또는 응시자 0명이면 조용히 종료.
     * DB 조회는 ReportReadService의 짧은 read-only transaction에서 snapshot으로 복사한다.
     */
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onExamCompleted(ExamCompletedEvent event) {
        Optional<ReportDispatchSnapshot> snapshot = reportReadService.loadAutoDispatchSnapshot(event.examId());
        if (snapshot.isEmpty()) {
            log.warn("[report] auto trigger skipped — exam not found examId={}", event.examId());
            return;
        }

        ReportDispatchSnapshot report = snapshot.get();
        if (report.examinees().isEmpty()) {
            log.info("[report] auto trigger skipped — no examinees examId={}", event.examId());
            return;
        }
        triggerInternal(report);
    }

    // ==================================================================== helpers

    /**
     * 응시자별 리포트 생성/발송 공통 처리.
     * 확정 감지 로그가 있는 응시자만 PDF를 생성해 발송하며, 개별 실패는 로그만 남기고 다음 응시자를 처리한다.
     */
    private ReportResponseDto.Dispatched triggerInternal(ReportDispatchSnapshot snapshot) {
        LocalDateTime startedAt = LocalDateTime.now();
        int dispatched = 0;
        int skipped = 0;

        List<Integer> examineeIds = snapshot.examinees().stream()
                .map(ReportDispatchSnapshot.ExamineeSnapshot::examineeId)
                .toList();

        Map<Integer, List<ReportDispatchSnapshot.DetectionSnapshot>> confirmedLogsByExamineeId = Map.of();
        boolean batchFetchSucceeded = false;
        try {
            confirmedLogsByExamineeId = reportReadService.findConfirmedDetectionsByExaminees(examineeIds);
            batchFetchSucceeded = true;
        } catch (Exception ex) {
            log.error("[report] batch fetch confirmed logs failed. fallback to per-examinee lookup. examId={}",
                    snapshot.examId(), ex);
        }

        for (ReportDispatchSnapshot.ExamineeSnapshot examinee : snapshot.examinees()) {
            try {
                List<ReportDispatchSnapshot.DetectionSnapshot> logs = batchFetchSucceeded
                        ? confirmedLogsByExamineeId.getOrDefault(examinee.examineeId(), List.of())
                        : reportReadService.findConfirmedDetectionsByExaminee(examinee.examineeId());
                ExamineeReportContext ctx = buildContext(snapshot, examinee, logs);
                if (ctx.detections().isEmpty()) {
                    // CONFIRMED 감지가 0건인 응시자는 발송 안 함 (자원 절약)
                    skipped++;
                    continue;
                }
                byte[] pdf = examineeReportRenderer.render(ctx);
                ExamineeReportMail mail = ExamineeReportMail.builder()
                        .to(examinee.email())
                        .examineeName(examinee.name())
                        .examTitle(snapshot.examTitle())
                        .proctorName(snapshot.proctorName())
                        .proctorEmail(snapshot.proctorEmail())
                        .pdfFileName(buildPdfFileName(snapshot))
                        .pdfBytes(pdf)
                        .build();
                reportMailDispatcher.dispatch(mail);
                dispatched++;
            } catch (Exception ex) {
                // 1건 실패가 전체를 막지 않음 — log + 다음 응시자로 진행
                log.error("[report] examinee={} pdf/dispatch failed", examinee.examineeId(), ex);
            }
        }

        log.info("[report] dispatched examId={} total={} dispatched={} skipped(noConfirmed)={}",
                snapshot.examId(), snapshot.examinees().size(), dispatched, skipped);
        return ReportResponseDto.Dispatched.of(snapshot.examId(), dispatched, startedAt);
    }

    /**
     * 응시자 1명의 PDF 렌더링 컨텍스트 채움.
     * 감지 로그는 CONFIRMED인 항목만, 시간 ASC 정렬로 포함.
     */
    private ExamineeReportContext buildContext(
            ReportDispatchSnapshot snapshot,
            ReportDispatchSnapshot.ExamineeSnapshot examinee,
            List<ReportDispatchSnapshot.DetectionSnapshot> logs
    ) {
        List<ExamineeReportContext.DetectionEntry> entries = logs.stream()
                .map(this::toDetectionEntry)
                .toList();

        return new ExamineeReportContext(
                snapshot.examTitle(),
                snapshot.scheduledStart(),
                snapshot.scheduledEnd(),
                examinee.examineeId(),
                examinee.name(),
                examinee.email(),
                snapshot.proctorName(),
                snapshot.proctorEmail(),
                snapshot.proctorOrganization(),
                entries
        );
    }

    /**
     * 감지 로그를 PDF 렌더링 항목으로 변환.
     * S3 이미지 다운로드에 실패하면 이미지 없이 항목을 생성해 리포트 생성을 계속한다.
     */
    private ExamineeReportContext.DetectionEntry toDetectionEntry(ReportDispatchSnapshot.DetectionSnapshot log) {
        // S3 이미지 다운로드 — 실패 시 null로 두고 PDF 생성 계속
        byte[] imageBytes = s3ImageDownloader.download(log.imageUrl()).orElse(null);
        return new ExamineeReportContext.DetectionEntry(
                log.logId(),
                log.vlmResult(),
                imageBytes,
                log.detectedAt()
        );
    }

    /**
     * PDF 파일명 — "{시험명}({yyyymmdd}) 부정행위 리포트.pdf".
     * 시험명에 파일시스템 비호환 문자가 포함되면 sanitize.
     * 날짜는 시험의 scheduledStart 기준 (시험이 시작된 날짜).
     */
    private String buildPdfFileName(ReportDispatchSnapshot snapshot) {
        String safeTitle = sanitizeForFileName(snapshot.examTitle());
        String dateStr = snapshot.scheduledStart() == null
                ? LocalDateTime.now().format(FILENAME_DATE_FMT)
                : snapshot.scheduledStart().format(FILENAME_DATE_FMT);
        return String.format("%s(%s) 부정행위 리포트.pdf", safeTitle, dateStr);
    }

    /**
     * 윈도우/유닉스 양쪽에서 안전한 파일명으로 정리 — 경로 구분자 / 따옴표 / 제어 문자 등 제거.
     */
    private static String sanitizeForFileName(String raw) {
        if (raw == null || raw.isBlank()) return "report";
        String cleaned = raw.replaceAll("[\\\\/:*?\"<>|\\r\\n\\t]", "")
                .trim();
        return cleaned.isEmpty() ? "report" : cleaned;
    }
}
