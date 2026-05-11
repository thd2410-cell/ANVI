package com.ssafy.anvi.web.domain.report.service;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 응시자 1명에 대한 부정 행위 리포트 PDF 렌더링 입력값.
 * 외부 entity를 그대로 받지 않고 단순 값 record로 변환 — 렌더러 단위 테스트가 entity 의존 없이 가능.
 * detections는 CONFIRMED인 로그만, 시간 ASC 정렬로 ReportService.buildContext가 채운다.
 */
public record ExamineeReportContext(
        // 시험
        String examTitle,
        LocalDateTime scheduledStart,
        LocalDateTime scheduledEnd,

        // 응시자
        Integer examineeId,
        String examineeName,
        String examineeEmail,

        // 감독관 (이의 제기 회신용)
        String proctorName,
        String proctorEmail,
        String proctorOrganization,

        // 부정 확정 감지 로그 (시간 ASC 정렬, verdict = TRUE 만)
        List<DetectionEntry> detections
) {

    /**
     * PDF의 감지 로그 테이블 한 줄 분량.
     * vlmResult는 "감지 내용" 컬럼 (VLM 모델의 자연어 판단 텍스트).
     * imageBytes는 "이미지" 컬럼 — S3에서 다운로드한 raw bytes. 다운로드 실패 시 null.
     */
    public record DetectionEntry(
            Integer logId,
            String vlmResult,
            byte[] imageBytes,
            LocalDateTime detectedAt
    ) {
    }
}
