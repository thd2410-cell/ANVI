package com.ssafy.anvi.app.domain.device.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.util.Map;

public class PrecheckRequestDto {

    @Schema(description = "배터리 최적화 단계 요청", name = "PrecheckBatteryRequest")
    public record Battery(
            @Schema(description = "기기 상태 점검 통과 여부", example = "true")
            @NotNull
            Boolean batteryOptimizationOff,

            @Schema(description = "기기 상태 정보 (배터리%, 저장공간 등 자유 구조 JSON)")
            Map<String, Object> deviceStatus
    ) {}

    @Schema(description = "본인 확인 단계 요청", name = "PrecheckIdentityRequest")
    public record Identity(
            @Schema(description = "OCR로 추출한 응시자 이름", example = "홍길동")
            @NotNull @NotBlank
            String extractedName
    ) {}

    @Schema(description = "환경 촬영 단계 요청", name = "PrecheckEnvironmentRequest")
    public record Environment(
            @Schema(description = "환경 촬영 검증 통과 여부 (온디바이스 금지 물품 판단 결과)", example = "true")
            @NotNull
            Boolean environmentVerified
    ) {}

    @Schema(description = "카메라 위치 단계 요청", name = "PrecheckCameraRequest")
    public record Camera(
            @Schema(description = "카메라 위치 확인 완료 여부", example = "true")
            @NotNull
            Boolean cameraPositionVerified
    ) {}
}
