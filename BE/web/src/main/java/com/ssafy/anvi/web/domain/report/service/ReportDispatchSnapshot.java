package com.ssafy.anvi.web.domain.report.service;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 리포트 발송에 필요한 DB 값을 트랜잭션 안에서 복사한 immutable snapshot.
 * S3/PDF/메일 작업은 JPA entity 대신 이 값 객체만 사용한다.
 */
public record ReportDispatchSnapshot(
        Integer examId,
        String examTitle,
        LocalDateTime scheduledStart,
        LocalDateTime scheduledEnd,
        String proctorName,
        String proctorEmail,
        String proctorOrganization,
        List<ExamineeSnapshot> examinees
) {

    public record ExamineeSnapshot(
            Integer examineeId,
            String name,
            String email
    ) {
    }

    public record DetectionSnapshot(
            Integer examineeId,
            Integer logId,
            String vlmResult,
            String imageUrl,
            LocalDateTime detectedAt
    ) {
    }
}
