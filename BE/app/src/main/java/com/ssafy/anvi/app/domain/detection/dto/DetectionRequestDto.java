package com.ssafy.anvi.app.domain.detection.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Map;

public class DetectionRequestDto {

    @Schema(description = "감지 로그 전송 요청", name = "DetectionLogRequest")
    public record Save(
            @Schema(description = "응시자 ID", example = "1")
            @NotNull
            Integer examineeId,

            @Schema(description = "앱 기준 감지 시각 (ISO 8601)", example = "2026-04-20T10:15:00")
            @NotNull
            LocalDateTime detectedAt,

            @Schema(description = "감지 유형", example = "CHEATING", allowableValues = {"SUSPICIOUS", "CHEATING"})
            @NotNull
            @Pattern(regexp = "SUSPICIOUS|CHEATING", message = "detectionType은 SUSPICIOUS 또는 CHEATING이어야 합니다.")
            String detectionType,

            @Schema(description = "VLM 판단 결과 텍스트")
            String vlmResult,

            @Schema(description = "VLM 시나리오 코드", example = "PHN_001")
            @Size(max = 10)
            String vlmScenario,

            @Schema(description = "AI 신뢰도 (0.0000~1.0000)", example = "0.9345")
            @DecimalMin("0.0")
            @DecimalMax("1.0")
            BigDecimal confidence,

            @Schema(description = "원본 추론 JSON (YOLO 감지 결과)")
            @NotNull
            Map<String, Object> rawInference
    ) {}
}
