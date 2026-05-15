package com.ssafy.anvi.web.domain.detection.dto;

import com.ssafy.anvi.web.domain.detection.entity.DetectionLog;
import com.ssafy.anvi.web.domain.detection.entity.DetectionLogStatus;
import com.ssafy.anvi.web.domain.detection.type.DetectionType;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Builder;
import lombok.Getter;
import org.springframework.data.domain.Page;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

public class DetectionLogResponseDto {

    @Schema(name = "DetectionLogInfoResponse")
    @Getter
    @Builder
    public static class LogInfo {

        @Schema(description = "감지 로그 ID", example = "1")
        private Integer logId;

        @Schema(description = "응시자 ID", example = "1")
        private Integer examineeId;

        @Schema(description = "감지 시각", example = "2026-04-20T10:15:00")
        private LocalDateTime detectedAt;

        @Schema(description = "감지 유형", example = "SUSPICIOUS",
                allowableValues = {"SUSPICIOUS", "CHEATING"})
        private DetectionType detectionType;

        @Schema(description = "VLM 시나리오 코드 (DB raw 그대로)", example = "PHN_001")
        private String vlmScenario;

        @Schema(description = "AI 신뢰도 (0.0~1.0)", example = "0.9345")
        private BigDecimal confidence;

        @Schema(description = "S3 비식별 이미지 URL", example = "https://s3.../img.jpg")
        private String imageUrl;

        @Schema(description = "최종 판정 (null=미판정, true=부정행위, false=오탐)",
                example = "false", nullable = true)
        private Boolean verdict;

        public static LogInfo from(DetectionLog log) {
            return from(log, log.getImageUrl());
        }

        public static LogInfo from(DetectionLog log, String imageUrl) {
            return LogInfo.builder()
                    .logId(log.getId())
                    .examineeId(log.getExaminee().getId())
                    .detectedAt(log.getDetectedAt())
                    .detectionType(log.getDetectionType())
                    .vlmScenario(log.getVlmScenario())
                    .confidence(log.getConfidence())
                    .imageUrl(imageUrl)
                    .verdict(log.getVerdict())
                    .build();
        }
    }

    @Schema(name = "DetectionLogListResponse")
    @Getter
    @Builder
    public static class LogList {

        @Schema(description = "전체 건수", example = "12")
        private long totalElements;

        @Schema(description = "전체 페이지 수", example = "1")
        private int totalPages;

        @Schema(description = "마지막 페이지 여부", example = "true")
        private boolean isLast;

        @Schema(description = "감지 로그 목록 (detectedAt DESC)")
        private List<LogInfo> logs;

        public static LogList from(Page<DetectionLog> page) {
            List<LogInfo> items = page.getContent().stream().map(LogInfo::from).toList();
            return LogList.builder()
                    .totalElements(page.getTotalElements())
                    .totalPages(page.getTotalPages())
                    .isLast(page.isLast())
                    .logs(items)
                    .build();
        }
    }

    @Schema(name = "DetectionLogDetailResponse")
    @Getter
    @Builder
    public static class Detail {

        @Schema(description = "감지 로그 ID", example = "1")
        private Integer logId;

        @Schema(description = "응시자 ID", example = "1")
        private Integer examineeId;

        @Schema(description = "감지 시각", example = "2026-04-20T10:15:00")
        private LocalDateTime detectedAt;

        @Schema(description = "감지 유형", example = "CHEATING")
        private DetectionType detectionType;

        @Schema(description = "VLM 판단 결과 텍스트", example = "응시자가 스마트폰을 조작하고 있습니다.")
        private String vlmResult;

        @Schema(description = "VLM 시나리오 코드", example = "PHN_001")
        private String vlmScenario;

        @Schema(description = "AI 신뢰도", example = "0.9800")
        private BigDecimal confidence;

        @Schema(description = "S3 비식별 이미지 URL", example = "https://s3.../img.jpg")
        private String imageUrl;

        @Schema(description = "원본 추론 JSON (raw_inference JSONB 그대로)",
                example = "{\"detected_objects\": [...]}", nullable = true)
        private String rawInference;

        @Schema(description = "최종 판정", example = "true", nullable = true)
        private Boolean verdict;

        @Schema(description = "생성 일시", example = "2026-04-20T10:15:01")
        private LocalDateTime createdAt;

        public static Detail from(DetectionLog log) {
            return from(log, log.getImageUrl());
        }

        public static Detail from(DetectionLog log, String imageUrl) {
            return Detail.builder()
                    .logId(log.getId())
                    .examineeId(log.getExaminee().getId())
                    .detectedAt(log.getDetectedAt())
                    .detectionType(log.getDetectionType())
                    .vlmResult(log.getVlmResult())
                    .vlmScenario(log.getVlmScenario())
                    .confidence(log.getConfidence())
                    .imageUrl(imageUrl)
                    .rawInference(log.getRawInference())
                    .verdict(log.getVerdict())
                    .createdAt(log.getCreatedAt())
                    .build();
        }
    }

    @Schema(name = "DetectionLogVerdictUpdatedResponse")
    @Getter
    @Builder
    public static class VerdictUpdated {

        @Schema(description = "감지 로그 ID", example = "1")
        private Integer logId;

        @Schema(description = "업데이트된 판정", example = "true")
        private Boolean verdict;

        @Schema(description = "수정 일시", example = "2026-04-20T11:00:00")
        private LocalDateTime modifiedAt;

        public static VerdictUpdated from(DetectionLog log) {
            return VerdictUpdated.builder()
                    .logId(log.getId())
                    .verdict(log.getVerdict())
                    .modifiedAt(log.getUpdatedAt())
                    .build();
        }
    }

    @Schema(name = "DetectionLogStatusHistoryItemResponse")
    @Getter
    @Builder
    public static class StatusHistoryItem {

        @Schema(description = "이력 ID", example = "1")
        private Integer detectionStatusId;

        @Schema(description = "상태 코드 (DB raw)", example = "DET_PND")
        private String code;

        @Schema(description = "변경 일시", example = "2026-04-20T11:00:00")
        private LocalDateTime changedAt;

        public static StatusHistoryItem from(DetectionLogStatus status) {
            return StatusHistoryItem.builder()
                    .detectionStatusId(status.getId())
                    .code(status.getCode())
                    .changedAt(status.getChangedAt())
                    .build();
        }
    }

    @Schema(name = "DetectionLogStatusHistoryResponse")
    @Getter
    @Builder
    public static class StatusHistory {

        @Schema(description = "리뷰 상태 이력 (최신순)")
        private List<StatusHistoryItem> statusHistory;

        public static StatusHistory of(List<StatusHistoryItem> items) {
            return StatusHistory.builder().statusHistory(items).build();
        }
    }
}
