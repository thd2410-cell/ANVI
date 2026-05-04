package com.ssafy.anvi.app.domain.device.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.util.Map;

public class DeviceRequestDto {

    @Schema(description = "기기 등록 요청", name = "DeviceRegisterRequest")
    public record Register(
            @Schema(description = "기기 모델명", example = "Galaxy S24")
            @Size(max = 60)
            String deviceModel,

            @Schema(description = "OS 버전", example = "Android 14")
            @Size(max = 30)
            String osVersion,

            @Schema(description = "앱 버전", example = "1.0.0")
            @Size(max = 15)
            String appVersion,

            @Schema(description = "기기 추가 정보 (자유 구조 JSON)")
            Map<String, Object> deviceInfo
    ) {}

    // AI 추론 자원 업데이트 요청
    // Android 앱이 TFLite Delegate 초기화 완료 후 실제 선택된 자원을 서버에 알려줌
    // 서버는 이 값을 그대로 저장하며, 허용값(NPU/GPU/CPU) 외에는 400 반환
    @Schema(description = "AI 추론 자원 업데이트 요청", name = "DeviceAiDelegateRequest")
    public record UpdateAiDelegate(
            // @Pattern이 실패하면 스프링이 자동으로 400 COMMON-002를 반환함
            // 서비스 레벨에서 별도 검증 불필요
            @Schema(description = "AI 추론 자원", example = "NPU", allowableValues = {"NPU", "GPU", "CPU"})
            @NotNull
            @Pattern(regexp = "NPU|GPU|CPU", message = "aiDelegate는 NPU, GPU, CPU 중 하나여야 합니다.")
            String aiDelegate
    ) {}

    // 기기 상태 변경 요청
    // 앱이 상태 전이(일시정지, 연결 끊김, 완료 등)를 서버에 알릴 때 사용
    // code 필드는 DB 코드값 직접 전송 (DEV_PAU 등)
    @Schema(description = "기기 상태 변경 요청", name = "DeviceStatusRequest")
    public record UpdateStatus(
            @Schema(description = "변경할 기기 상태 코드", example = "DEV_PAU",
                    allowableValues = {"DEV_CON", "DEV_PAU", "DEV_DIS", "DEV_CMP"})
            @NotNull
            String code
    ) {}
}
