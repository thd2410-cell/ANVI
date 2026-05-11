package com.ssafy.anvi.web.domain.exam.event;

/**
 * 시험이 COMPLETED 상태로 전이된 직후 publish 되는 도메인 이벤트.
 * ReportService.onExamCompleted 가 AFTER_COMMIT 으로 수신해 응시자별 PDF 리포트 일괄 발송을 trigger 한다.
 * Exam → Report 패키지 결합도를 최소화 — ExamService 는 ReportService 를 모른다.
 */
public record ExamCompletedEvent(Integer examId) {
}
