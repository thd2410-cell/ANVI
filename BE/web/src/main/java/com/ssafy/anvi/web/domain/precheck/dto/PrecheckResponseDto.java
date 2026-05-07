package com.ssafy.anvi.web.domain.precheck.dto;

import com.ssafy.anvi.web.domain.precheck.entity.PrecheckResult;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Builder;
import lombok.Getter;

public class PrecheckResponseDto {

    @Schema(name = "PrecheckResultResponse")
    @Getter
    @Builder
    public static class Result {

        @Schema(description = "기기 ID", example = "1")
        private Integer deviceId;

        @Schema(description = "본인 확인 통과 여부", example = "true")
        private Boolean identityVerified;

        @Schema(description = "환경 촬영 검증 통과 여부", example = "true")
        private Boolean environmentVerified;

        @Schema(description = "카메라 위치 확인 완료 여부", example = "true")
        private Boolean cameraPositionVerified;

        @Schema(description = "배터리 최적화 해제 여부", example = "true")
        private Boolean batteryOptimizationOff;

        @Schema(description = "전체 통과 여부", example = "true")
        private Boolean allPassed;

        @Schema(description = "기기 상태 정보 (JSON).",
                nullable = true,
                example = "{\"battery\": 87, \"storage_free_mb\": 12000}")
        private String deviceStatus;

        public static Result from(PrecheckResult p) {
            return Result.builder()
                    .deviceId(p.getDevice().getId())
                    .identityVerified(p.getIdentityVerified())
                    .environmentVerified(p.getEnvironmentVerified())
                    .cameraPositionVerified(p.getCameraPositionVerified())
                    .batteryOptimizationOff(p.getBatteryOptimizationOff())
                    .allPassed(p.allPassed())
                    .deviceStatus(p.getDeviceStatus())
                    .build();
        }
    }
}
