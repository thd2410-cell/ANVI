package com.ssafy.anvi.web.domain.examinee.dto;

import com.ssafy.anvi.web.domain.examinee.entity.Examinee;
import com.ssafy.anvi.web.domain.examinee.entity.ExamineeStatus;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Builder;
import lombok.Getter;
import org.springframework.data.domain.Page;

import java.time.LocalDateTime;
import java.util.List;

public class ExamineeResponseDto {

    @Schema(name = "ExamineeCreatedResponse")
    @Getter
    @Builder
    public static class Created {

        @Schema(description = "응시자 ID", example = "1")
        private Integer examineeId;

        @Schema(description = "이름", example = "홍길동")
        private String name;

        @Schema(description = "6자리 PIN 코드", example = "123456")
        private String pinCode;

        @Schema(description = "생성 일시", example = "2026-04-28T10:00:00")
        private LocalDateTime createdAt;

        public static Created from(Examinee examinee) {
            return Created.builder()
                    .examineeId(examinee.getId())
                    .name(examinee.getName())
                    .pinCode(examinee.getPinCode())
                    .createdAt(examinee.getCreatedAt())
                    .build();
        }
    }

    @Schema(name = "ExamineeUpdatedResponse")
    @Getter
    @Builder
    public static class Updated {

        @Schema(description = "응시자 ID", example = "1")
        private Integer examineeId;

        @Schema(description = "수정 일시", example = "2026-04-28T11:00:00")
        private LocalDateTime modifiedAt;

        public static Updated from(Examinee examinee) {
            return Updated.builder()
                    .examineeId(examinee.getId())
                    .modifiedAt(examinee.getUpdatedAt())
                    .build();
        }
    }

    @Schema(name = "ExamineePinReissuedResponse")
    @Getter
    @Builder
    public static class PinReissued {

        @Schema(description = "응시자 ID", example = "1")
        private Integer examineeId;

        @Schema(description = "새로 발급된 6자리 PIN 코드", example = "654321")
        private String pinCode;

        @Schema(description = "발급 일시 (= updatedAt)", example = "2026-04-28T12:00:00")
        private LocalDateTime createdAt;

        public static PinReissued of(Examinee examinee, String newPin) {
            return PinReissued.builder()
                    .examineeId(examinee.getId())
                    .pinCode(newPin)
                    .createdAt(examinee.getUpdatedAt())
                    .build();
        }
    }

    @Schema(name = "ExamineeInfoResponse")
    @Getter
    @Builder
    public static class ExamineeInfo {

        @Schema(description = "응시자 ID", example = "1")
        private Integer examineeId;

        @Schema(description = "이름", example = "홍길동")
        private String name;

        @Schema(description = "이메일", example = "gildong@anvi.com")
        private String email;

        @Schema(description = "현재 상태 value 문자열. 알 수 없는 코드는 raw 값(TKR_???) 그대로 노출.",
                example = "REGISTERED")
        private String currentStatus;

        @Schema(description = "사전 점검 완료 여부 (precheck 도메인 미구현 — 현재 항상 false)",
                example = "false")
        private Boolean precheckDone;

        public static ExamineeInfo from(Examinee examinee, String currentStatus, boolean precheckDone) {
            return ExamineeInfo.builder()
                    .examineeId(examinee.getId())
                    .name(examinee.getName())
                    .email(examinee.getEmail())
                    .currentStatus(currentStatus)
                    .precheckDone(precheckDone)
                    .build();
        }
    }

    @Schema(name = "ExamineeListResponse")
    @Getter
    @Builder
    public static class ExamineeList {

        @Schema(description = "전체 응시자 수", example = "30")
        private long totalElements;

        @Schema(description = "전체 페이지 수", example = "2")
        private int totalPages;

        @Schema(description = "마지막 페이지 여부", example = "false")
        private boolean isLast;

        @Schema(description = "응시자 목록")
        private List<ExamineeInfo> examinees;

        public static ExamineeList from(Page<Examinee> page, List<ExamineeInfo> items) {
            return ExamineeList.builder()
                    .totalElements(page.getTotalElements())
                    .totalPages(page.getTotalPages())
                    .isLast(page.isLast())
                    .examinees(items)
                    .build();
        }
    }

    @Schema(name = "ExamineeDeviceInfoResponse")
    @Getter
    @Builder
    public static class DeviceInfo {

        @Schema(description = "기기 모델", example = "Galaxy S24", nullable = true)
        private String deviceModel;

        @Schema(description = "OS 버전", example = "Android 14", nullable = true)
        private String osVersion;

        @Schema(description = "ANVI 앱 버전", example = "1.2.3", nullable = true)
        private String appVersion;

        @Schema(description = "AI 추론 자원 (NPU/GPU/CPU)", example = "NPU", nullable = true)
        private String aiDelegate;

        @Schema(description = "마지막 하트비트 일시", example = "2026-04-28T10:30:00", nullable = true)
        private LocalDateTime lastHeartbeat;
    }

    @Schema(name = "ExamineePrecheckInfoResponse")
    @Getter
    @Builder
    public static class PrecheckInfo {

        @Schema(description = "본인 확인 통과 여부", example = "true", nullable = true)
        private Boolean identityVerified;

        @Schema(description = "환경 촬영 검증 통과 여부", example = "true", nullable = true)
        private Boolean environmentVerified;

        @Schema(description = "카메라 위치 확인 완료 여부", example = "true", nullable = true)
        private Boolean cameraPositionVerified;

        @Schema(description = "배터리 최적화 해제 여부", example = "true", nullable = true)
        private Boolean batteryOptimizationOff;
    }

    @Schema(name = "ExamineeDetailResponse")
    @Getter
    @Builder
    public static class Detail {

        @Schema(description = "응시자 ID", example = "1")
        private Integer examineeId;

        @Schema(description = "이름", example = "홍길동")
        private String name;

        @Schema(description = "이메일", example = "hong@ssafy.com")
        private String email;

        @Schema(description = "현재 상태 value 문자열", example = "CONNECTED")
        private String currentStatus;

        @Schema(description = "기기 정보 (device 도메인 미구현 — 현재 항상 null)", nullable = true)
        private DeviceInfo device;

        @Schema(description = "사전 점검 (precheck 도메인 미구현 — 현재 항상 null)", nullable = true)
        private PrecheckInfo precheck;

        public static Detail from(Examinee examinee, String currentStatus,
                                  DeviceInfo device, PrecheckInfo precheck) {
            return Detail.builder()
                    .examineeId(examinee.getId())
                    .name(examinee.getName())
                    .email(examinee.getEmail())
                    .currentStatus(currentStatus)
                    .device(device)
                    .precheck(precheck)
                    .build();
        }
    }

    @Schema(name = "ExamineeMessageResponse")
    @Getter
    @Builder
    public static class Message {

        @Schema(description = "처리 결과 메시지", example = "응시자가 삭제되었습니다.")
        private String message;

        public static Message of(String message) {
            return Message.builder().message(message).build();
        }
    }

    @Schema(name = "ExamineeStatusHistoryItemResponse")
    @Getter
    @Builder
    public static class StatusHistoryItem {

        @Schema(description = "이력 ID", example = "1")
        private Integer examineeStatusId;

        @Schema(description = "상태 코드", example = "TKR_CON")
        private String code;

        @Schema(description = "상태 변경 일시", example = "2026-04-28T10:05:00")
        private LocalDateTime changedAt;

        public static StatusHistoryItem from(ExamineeStatus status) {
            return StatusHistoryItem.builder()
                    .examineeStatusId(status.getId())
                    .code(status.getCode())
                    .changedAt(status.getChangedAt())
                    .build();
        }
    }

    @Schema(name = "ExamineeStatusHistoryResponse")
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
