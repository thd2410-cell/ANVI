package com.ssafy.anvi.web.domain.report.service;

import com.ssafy.anvi.web.domain.detection.entity.DetectionLog;
import com.ssafy.anvi.web.domain.detection.repository.DetectionLogRepository;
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
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * 응시자별 PDF 리포트 일괄 발송 도메인 서비스.
 * 수동 호출은 dispatch, 자동 trigger 는 ExamCompletedEvent listener (AFTER_COMMIT) 가 받는다.
 * 자동 1회 + 감독관 수동 N회 모두 정상 동작 — 동일 응시자에게 중복 발송될 수 있다 (멱등성 책임은 호출자).
 * 응시자 1명 단위로 try/catch — 1건 실패가 전체 발송을 막지 않는다.
 */
@Slf4j
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ReportService {

    private final ExamRepository examRepository;
    private final ExamStatusRepository examStatusRepository;
    private final ExamineeRepository examineeRepository;
    private final DetectionLogRepository detectionLogRepository;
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
        Exam exam = loadExamOwned(proctorId, examId);

        String currentCode = examStatusRepository
                .findTopByExamIdOrderByChangedAtDescIdDesc(examId)
                .map(ExamStatus::getCode)
                .map(String::trim)
                .orElse(null);
        if (!ExamStatusCode.COMPLETED.dbCode().equals(currentCode)) {
            throw new BusinessException(ErrorCode.REPORT_EXAM_NOT_COMPLETED);
        }

        List<Examinee> examinees = examineeRepository
                .findByExamIdAndDeletedFalse(examId, Pageable.unpaged())
                .getContent();
        if (examinees.isEmpty()) {
            throw new BusinessException(ErrorCode.REPORT_NO_EXAMINEES);
        }

        return triggerInternal(exam, exam.getProctor(), examinees);
    }

    // ============================================================ 자동 호출 — listener

    /**
     * EXM_CMP 전이 트랜잭션 커밋 후 자동 발송.
     * 시험 미존재 또는 응시자 0명이면 조용히 종료.
     * REQUIRES_NEW: AFTER_COMMIT 시점엔 원본 트랜잭션이 이미 커밋되어 join 할 트랜잭션이 없으므로,
     * Spring 6 의 RestrictedTransactionalEventListenerFactory 요건상 새 트랜잭션을 열어야 한다.
     */
    @Transactional(propagation = Propagation.REQUIRES_NEW, readOnly = true)
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onExamCompleted(ExamCompletedEvent event) {
        Exam exam = examRepository.findByIdAndDeletedFalse(event.examId()).orElse(null);
        if (exam == null) {
            log.warn("[report] auto trigger skipped — exam not found examId={}", event.examId());
            return;
        }
        List<Examinee> examinees = examineeRepository
                .findByExamIdAndDeletedFalse(event.examId(), Pageable.unpaged())
                .getContent();
        if (examinees.isEmpty()) {
            log.info("[report] auto trigger skipped — no examinees examId={}", event.examId());
            return;
        }
        triggerInternal(exam, exam.getProctor(), examinees);
    }

    // ==================================================================== helpers

    /**
     * 응시자별 리포트 생성/발송 공통 처리.
     * 확정 감지 로그가 있는 응시자만 PDF를 생성해 발송하며, 개별 실패는 로그만 남기고 다음 응시자를 처리한다.
     */
    private ReportResponseDto.Dispatched triggerInternal(
            Exam exam, Proctor proctor, List<Examinee> examinees) {
        LocalDateTime startedAt = LocalDateTime.now();
        int dispatched = 0;
        int skipped = 0;

        Map<Integer, List<DetectionLog>> confirmedLogsByExamineeId = Map.of();
        boolean batchFetchSucceeded = false;
        try {
            confirmedLogsByExamineeId = fetchConfirmedLogsByExaminees(examinees);
            batchFetchSucceeded = true;
        } catch (Exception ex) {
            log.error("[report] batch fetch confirmed logs failed. fallback to per-examinee lookup. examId={}",
                    exam.getId(), ex);
        }

        for (Examinee examinee : examinees) {
            try {
                List<DetectionLog> logs = batchFetchSucceeded
                        ? confirmedLogsByExamineeId.getOrDefault(examinee.getId(), List.of())
                        : detectionLogRepository.findByExamineeIdAndVerdictTrueAndDeletedFalseOrderByDetectedAtAsc(
                                examinee.getId());
                ExamineeReportContext ctx = buildContext(
                        exam,
                        examinee,
                        proctor,
                        logs
                );
                if (ctx.detections().isEmpty()) {
                    // CONFIRMED 감지가 0건인 응시자는 발송 안 함 (자원 절약)
                    skipped++;
                    continue;
                }
                byte[] pdf = examineeReportRenderer.render(ctx);
                ExamineeReportMail mail = ExamineeReportMail.builder()
                        .to(examinee.getEmail())
                        .examineeName(examinee.getName())
                        .examTitle(exam.getTitle())
                        .proctorName(proctor.getName())
                        .proctorEmail(proctor.getEmail())
                        .pdfFileName(buildPdfFileName(exam, examinee))
                        .pdfBytes(pdf)
                        .build();
                reportMailDispatcher.dispatch(mail);
                dispatched++;
            } catch (Exception ex) {
                // 1건 실패가 전체를 막지 않음 — log + 다음 응시자로 진행
                log.error("[report] examinee={} pdf/dispatch failed", examinee.getId(), ex);
            }
        }

        log.info("[report] dispatched examId={} total={} dispatched={} skipped(noConfirmed)={}",
                exam.getId(), examinees.size(), dispatched, skipped);
        return ReportResponseDto.Dispatched.of(exam.getId(), dispatched, startedAt);
    }

    /**
     * 응시자 1명의 PDF 렌더링 컨텍스트 채움.
     * 감지 로그는 CONFIRMED인 항목만, 시간 ASC 정렬로 포함.
     */
    private ExamineeReportContext buildContext(
            Exam exam,
            Examinee examinee,
            Proctor proctor,
            List<DetectionLog> logs
    ) {
        List<ExamineeReportContext.DetectionEntry> entries = logs.stream()
                .map(this::toDetectionEntry)
                .toList();

        return new ExamineeReportContext(
                exam.getTitle(),
                exam.getScheduledStart(),
                exam.getScheduledEnd(),
                examinee.getId(),
                examinee.getName(),
                examinee.getEmail(),
                proctor.getName(),
                proctor.getEmail(),
                proctor.getOrganization(),
                entries
        );
    }

    /**
     * 응시자 목록의 부정 확정 로그를 한 번에 조회해 응시자 ID별로 그룹핑.
     */
    private Map<Integer, List<DetectionLog>> fetchConfirmedLogsByExaminees(List<Examinee> examinees) {
        if (examinees.isEmpty()) return Map.of();

        List<Integer> examineeIds = examinees.stream()
                .map(Examinee::getId)
                .toList();

        List<DetectionLog> logs = detectionLogRepository
                .findByExamineeIdInAndVerdictTrueAndDeletedFalseOrderByExamineeIdAscDetectedAtAsc(examineeIds);

        Map<Integer, List<DetectionLog>> grouped = new HashMap<>();
        for (DetectionLog log : logs) {
            Integer examineeId = log.getExaminee().getId();
            grouped.computeIfAbsent(examineeId, k -> new java.util.ArrayList<>()).add(log);
        }
        return grouped;
    }

    /**
     * 감지 로그를 PDF 렌더링 항목으로 변환.
     * S3 이미지 다운로드에 실패하면 이미지 없이 항목을 생성해 리포트 생성을 계속한다.
     */
    private ExamineeReportContext.DetectionEntry toDetectionEntry(DetectionLog log) {
        // S3 이미지 다운로드 — 실패 시 null로 두고 PDF 생성 계속
        byte[] imageBytes = s3ImageDownloader.download(log.getImageUrl()).orElse(null);
        return new ExamineeReportContext.DetectionEntry(
                log.getId(),
                log.getVlmResult(),
                imageBytes,
                log.getDetectedAt()
        );
    }

    /**
     * PDF 파일명 — "{시험명}({yyyymmdd}) 부정행위 리포트.pdf".
     * 시험명에 파일시스템 비호환 문자가 포함되면 sanitize.
     * 날짜는 시험의 scheduledStart 기준 (시험이 시작된 날짜).
     */
    private String buildPdfFileName(Exam exam, Examinee examinee) {
        String safeTitle = sanitizeForFileName(exam.getTitle());
        String dateStr = exam.getScheduledStart() == null
                ? LocalDateTime.now().format(FILENAME_DATE_FMT)
                : exam.getScheduledStart().format(FILENAME_DATE_FMT);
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

    /**
     * 시험 조회 + 소유권 검증.
     * 시험이 존재하지 않거나 타 감독관 소유면 모두 EXAM_NOT_FOUND를 던진다.
     */
    private Exam loadExamOwned(Integer proctorId, Integer examId) {
        Exam exam = examRepository.findByIdAndDeletedFalse(examId)
                .orElseThrow(() -> new BusinessException(ErrorCode.EXAM_NOT_FOUND));
        if (!Objects.equals(exam.getProctor().getId(), proctorId)) {
            // resource ID enumeration 방지: ACCESS_DENIED 대신 NOT_FOUND 통일
            throw new BusinessException(ErrorCode.EXAM_NOT_FOUND);
        }
        return exam;
    }
}
