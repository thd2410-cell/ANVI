package com.ssafy.anvi.web.domain.device.dto;

import com.ssafy.anvi.web.domain.device.entity.ExamineeDevice;
import com.ssafy.anvi.web.domain.device.entity.ExamineeDeviceStatus;
import com.ssafy.anvi.web.domain.device.type.AiDelegate;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Builder;
import lombok.Getter;

import java.time.LocalDateTime;
import java.util.List;

public class DeviceResponseDto {

    @Schema(name = "DeviceInfoResponse")
    @Getter
    @Builder
    public static class Info {

        @Schema(description = "기기 ID", example = "1")
        private Integer deviceId;

        @Schema(description = "기기 모델", example = "Galaxy S24", nullable = true)
        private String deviceModel;

        @Schema(description = "OS 버전", example = "Android 14", nullable = true)
        private String osVersion;

        @Schema(description = "ANVI 앱 버전", example = "1.2.3", nullable = true)
        private String appVersion;

        @Schema(description = "AI 추론 자원", example = "NPU",
                nullable = true,
                allowableValues = {"NPU", "GPU", "CPU"})
        private AiDelegate aiDelegate;

        @Schema(description = "추가 기기 정보 (JSONB raw String). 배터리/저장 공간 등 자유 구조.",
                nullable = true,
                example = "{\"battery\": 85, \"storage_free_mb\": 12000}")
        private String deviceInfo;

        @Schema(description = "현재 연결 상태 value 문자열. 이력 0건이면 null (비정상 상태).",
                example = "CONNECTED",
                nullable = true,
                allowableValues = {"CONNECTED", "DISCONNECTED", "COMPLETED"})
        private String currentStatus;

        @Schema(description = "마지막 하트비트 일시", example = "2026-04-20T10:30:00", nullable = true)
        private LocalDateTime lastHeartbeat;

        @Schema(description = "기기 등록 일시", example = "2026-04-20T09:55:00")
        private LocalDateTime createdAt;

        public static Info from(ExamineeDevice device, String currentStatus) {
            return Info.builder()
                    .deviceId(device.getId())
                    .deviceModel(device.getDeviceModel())
                    .osVersion(device.getOsVersion())
                    .appVersion(device.getAppVersion())
                    .aiDelegate(device.getAiDelegate())
                    .deviceInfo(device.getDeviceInfo())
                    .currentStatus(currentStatus)
                    .lastHeartbeat(device.getLastHeartbeat())
                    .createdAt(device.getCreatedAt())
                    .build();
        }
    }

    @Schema(name = "DeviceStatusHistoryItemResponse")
    @Getter
    @Builder
    public static class StatusHistoryItem {

        @Schema(description = "이력 ID", example = "1")
        private Integer deviceStatusId;

        @Schema(description = "상태 코드 (DB raw)", example = "DEV_CON",
                allowableValues = {"DEV_CON", "DEV_DIS", "DEV_CMP"})
        private String code;

        @Schema(description = "상태 변경 일시", example = "2026-04-20T10:05:00")
        private LocalDateTime changedAt;

        public static StatusHistoryItem from(ExamineeDeviceStatus status) {
            return StatusHistoryItem.builder()
                    .deviceStatusId(status.getId())
                    .code(status.getCode() == null ? null : status.getCode().trim())
                    .changedAt(status.getChangedAt())
                    .build();
        }
    }

    @Schema(name = "DeviceStatusHistoryResponse")
    @Getter
    @Builder
    public static class StatusHistory {

        @Schema(description = "상태 이력 (최신순)")
        private List<StatusHistoryItem> statusHistory;

        public static StatusHistory of(List<StatusHistoryItem> items) {
            return StatusHistory.builder().statusHistory(items).build();
        }
    }
}
