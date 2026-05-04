package com.ssafy.anvi.app.domain.device.dto;

import com.ssafy.anvi.app.domain.device.entity.ExamineeDevice;
import com.ssafy.anvi.app.domain.device.entity.ExamineeDeviceStatus;
import io.swagger.v3.oas.annotations.media.Schema;

import java.time.LocalDateTime;

public class DeviceResponseDto {

    @Schema(description = "기기 등록 응답", name = "DeviceRegisterResponse")
    public record Register(
            @Schema(description = "기기 ID", example = "42")
            Integer deviceId,

            @Schema(description = "이번 세션의 사전 점검 ID", example = "17")
            Integer precheckId,

            @Schema(description = "등록 처리 일시 (ISO 8601)")
            LocalDateTime createdAt
    ) {}

    // AI 추론 자원 업데이트 응답
    // dirty checking으로 저장된 device 엔티티에서 바로 변환
    @Schema(description = "AI 추론 자원 업데이트 응답", name = "DeviceAiDelegateResponse")
    public record AiDelegate(
            @Schema(description = "기기 ID", example = "42") Integer deviceId,
            @Schema(description = "업데이트된 AI 추론 자원", example = "NPU") String aiDelegate
    ) {
        // 엔티티를 직접 받아서 변환 — 서비스에서 별도 필드 추출 없이 한 줄로 호출 가능
        public static AiDelegate from(ExamineeDevice device) {
            return new AiDelegate(device.getId(), device.getAiDelegate());
        }
    }

    // 기기 상태 변경 응답
    // 명세 기준에서 확장: 변경 전/후 상태를 함께 반환하여 클라이언트가 전이 결과를 명확히 알 수 있게 함
    @Schema(description = "기기 상태 변경 응답", name = "DeviceStatusResponse")
    public record StatusChanged(
            @Schema(description = "기기 ID", example = "42") Integer deviceId,
            @Schema(description = "변경 전 기기 상태 코드", example = "DEV_CON") String previousCode,
            @Schema(description = "변경 후 기기 상태 코드", example = "DEV_PAU") String currentCode,
            @Schema(description = "상태 변경 일시 (ISO 8601)") LocalDateTime changedAt
    ) {
        // previousCode: 전이 검증에 사용한 현재 상태 (서비스에서 조회한 값)
        // currentCode: 실제 저장된 새 상태 (target.dbCode())
        public static StatusChanged of(Integer deviceId, String previousCode,
                                       String currentCode, LocalDateTime changedAt) {
            return new StatusChanged(deviceId, previousCode, currentCode, changedAt);
        }
    }
}
