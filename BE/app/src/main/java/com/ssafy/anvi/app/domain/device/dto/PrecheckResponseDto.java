package com.ssafy.anvi.app.domain.device.dto;

import com.ssafy.anvi.app.domain.device.entity.PrecheckResult;
import io.swagger.v3.oas.annotations.media.Schema;

import java.time.LocalDateTime;

public class PrecheckResponseDto {

    @Schema(description = "사전 점검 단계별 저장 결과 (PATCH 공용 응답)", name = "PrecheckStepResponse")
    public record StepResult(
            @Schema(description = "사전 점검 ID", example = "17")
            Integer precheckId,
            @Schema(description = "기기 ID", example = "42")
            Integer deviceId,
            @Schema(description = "기기 상태 점검 통과 여부", example = "true")
            Boolean batteryOptimizationOff,
            @Schema(description = "본인 확인 통과 여부", example = "true")
            Boolean identityVerified,
            @Schema(description = "환경 촬영 검증 통과 여부", example = "false")
            Boolean environmentVerified,
            @Schema(description = "카메라 위치 확인 완료 여부", example = "false")
            Boolean cameraPositionVerified,
            @Schema(description = "전체 통과 여부", example = "false")
            boolean allPassed,
            @Schema(description = "마지막 수정 일시 (ISO 8601)")
            LocalDateTime modifiedAt
    ) {
        public static StepResult from(PrecheckResult precheck) {
            return new StepResult(
                    precheck.getId(),
                    precheck.getDevice().getId(),
                    precheck.getBatteryOptimizationOff(),
                    precheck.getIdentityVerified(),
                    precheck.getEnvironmentVerified(),
                    precheck.getCameraPositionVerified(),
                    precheck.isAllPassed(),
                    precheck.getUpdatedAt()
            );
        }
    }

    @Schema(description = "사전 점검 조회 결과 (GET 응답)", name = "PrecheckDetailResponse")
    public record Detail(
            @Schema(description = "사전 점검 ID", example = "17")
            Integer precheckId,
            @Schema(description = "기기 ID", example = "42")
            Integer deviceId,
            @Schema(description = "기기 상태 점검 통과 여부", example = "true")
            Boolean batteryOptimizationOff,
            @Schema(description = "본인 확인 통과 여부", example = "true")
            Boolean identityVerified,
            @Schema(description = "환경 촬영 검증 통과 여부", example = "false")
            Boolean environmentVerified,
            @Schema(description = "카메라 위치 확인 완료 여부", example = "false")
            Boolean cameraPositionVerified,
            @Schema(description = "전체 통과 여부", example = "false")
            boolean allPassed
    ) {
        public static Detail from(PrecheckResult precheck) {
            return new Detail(
                    precheck.getId(),
                    precheck.getDevice().getId(),
                    precheck.getBatteryOptimizationOff(),
                    precheck.getIdentityVerified(),
                    precheck.getEnvironmentVerified(),
                    precheck.getCameraPositionVerified(),
                    precheck.isAllPassed()
            );
        }
    }
}
