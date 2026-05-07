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

        @Schema(description = "사전 점검 완료 여부. device가 없거나 precheck가 없으면 false.",
                example = "true")
        private Boolean precheckDone;

        @Schema(description = "응시자별 감지 통계 (CHEATING / SUSPICIOUS 카운트)")
        private DetectionTypeCount detectionStats;

        public static ExamineeInfo from(Examinee examinee, String currentStatus, boolean precheckDone,
                                        DetectionTypeCount detectionStats) {
            return ExamineeInfo.builder()
                    .examineeId(examinee.getId())
                    .name(examinee.getName())
                    .email(examinee.getEmail())
                    .currentStatus(currentStatus)
                    .precheckDone(precheckDone)
                    .detectionStats(detectionStats)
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

        @Schema(description = "추가 기기 정보 (JSON). 배터리/저장 공간 등 자유 구조.",
                nullable = true,
                example = "{\"battery\": 85, \"storage_free_mb\": 12000}")
        private String deviceInfo;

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

        @Schema(description = "전체 통과 여부", example = "true", nullable = true)
        private Boolean allPassed;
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

        @Schema(description = "기기 정보. 응시자에게 등록된 device가 없으면 null.", nullable = true)
        private DeviceInfo device;

        @Schema(description = "사전 점검 결과. device 또는 precheck 가 없으면 null.",
                nullable = true)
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

    @Schema(name = "ExamineeDashboardResponse")
    @Getter
    @Builder
    public static class Dashboard {

        @Schema(description = "응시자 헤더/접속 정보")
        private ExamineeSnapshot examinee;

        @Schema(description = "시험 헤더/일정 정보")
        private ExamSnapshot exam;

        @Schema(description = "감지 통계")
        private DetectionStats detectionStats;

        public static Dashboard of(ExamineeSnapshot examinee, ExamSnapshot exam, DetectionStats stats) {
            return Dashboard.builder()
                    .examinee(examinee)
                    .exam(exam)
                    .detectionStats(stats)
                    .build();
        }
    }

    @Schema(name = "ExamineeDashboardExamineeSnapshot")
    @Getter
    @Builder
    public static class ExamineeSnapshot {

        @Schema(description = "응시자 ID", example = "1")
        private Integer examineeId;

        @Schema(description = "이름", example = "홍길동")
        private String name;

        @Schema(description = "현재 상태 value 문자열", example = "CONNECTED")
        private String currentStatus;

        @Schema(description = "첫 접속 시각 (TKR_CON 의 첫 이력 changedAt). 미접속이면 null.",
                nullable = true, example = "2026-04-10T13:52:00")
        private LocalDateTime connectedAt;

        @Schema(description = "기기 연결 상태 value 문자열. device가 없거나 이력 0건이면 null.",
                nullable = true,
                allowableValues = {"CONNECTED", "DISCONNECTED", "COMPLETED"})
        private String deviceConnectionStatus;

        public static ExamineeSnapshot of(Examinee examinee, String currentStatus,
                                          LocalDateTime connectedAt,
                                          String deviceConnectionStatus) {
            return ExamineeSnapshot.builder()
                    .examineeId(examinee.getId())
                    .name(examinee.getName())
                    .currentStatus(currentStatus)
                    .connectedAt(connectedAt)
                    .deviceConnectionStatus(deviceConnectionStatus)
                    .build();
        }
    }

    @Schema(name = "ExamineeDashboardExamSnapshot")
    @Getter
    @Builder
    public static class ExamSnapshot {

        @Schema(description = "시험 ID", example = "10")
        private Integer examId;

        @Schema(description = "시험 제목", example = "SSAFY 알고리즘 테스트")
        private String title;

        @Schema(description = "시험 예정 시작 시각", example = "2026-04-10T14:00:00")
        private LocalDateTime scheduledStart;

        @Schema(description = "시험 예정 종료 시각", example = "2026-04-10T16:00:00")
        private LocalDateTime scheduledEnd;

        @Schema(description = "현재 상태 value 문자열", example = "IN_PROGRESS")
        private String currentStatus;

        public static ExamSnapshot of(com.ssafy.anvi.web.domain.exam.entity.Exam exam,
                                      String currentStatus) {
            return ExamSnapshot.builder()
                    .examId(exam.getId())
                    .title(exam.getTitle())
                    .scheduledStart(exam.getScheduledStart())
                    .scheduledEnd(exam.getScheduledEnd())
                    .currentStatus(currentStatus)
                    .build();
        }
    }

    @Schema(name = "ExamineeDashboardDetectionStats")
    @Getter
    @Builder
    public static class DetectionStats {

        @Schema(description = "감지 로그 총 개수", example = "5")
        private long total;

        @Schema(description = "탐지 유형별 분포")
        private DetectionTypeCount byType;

        @Schema(description = "판정별 분포")
        private VerdictCount byVerdict;

        @Schema(description = "VLM 시나리오별 분포 (count DESC)")
        private List<VlmScenarioCount> byVlmScenario;

        public static DetectionStats of(long total, DetectionTypeCount byType,
                                        VerdictCount byVerdict, List<VlmScenarioCount> byVlmScenario) {
            return DetectionStats.builder()
                    .total(total)
                    .byType(byType)
                    .byVerdict(byVerdict)
                    .byVlmScenario(byVlmScenario)
                    .build();
        }
    }

    @Schema(name = "ExamineeDashboardDetectionTypeCount")
    @Getter
    @Builder
    public static class DetectionTypeCount {

        @Schema(description = "부정행위 카운트", example = "2")
        private long cheating;

        @Schema(description = "의심 행동 카운트", example = "3")
        private long suspicious;

        public static DetectionTypeCount of(long cheating, long suspicious) {
            return DetectionTypeCount.builder()
                    .cheating(cheating)
                    .suspicious(suspicious)
                    .build();
        }

        public static DetectionTypeCount zero() {
            return DetectionTypeCount.builder().cheating(0L).suspicious(0L).build();
        }

        public long total() {
            return cheating + suspicious;
        }
    }

    @Schema(name = "ExamineeDashboardVerdictCount")
    @Getter
    @Builder
    public static class VerdictCount {

        @Schema(description = "미처리", example = "4")
        private long pending;

        @Schema(description = "부정 확정", example = "1")
        private long confirmed;

        @Schema(description = "오탐 처리", example = "0")
        private long falsePositive;

        public static VerdictCount of(long pending, long confirmed, long falsePositive) {
            return VerdictCount.builder()
                    .pending(pending)
                    .confirmed(confirmed)
                    .falsePositive(falsePositive)
                    .build();
        }
    }

    @Schema(name = "ExamineeDashboardVlmScenarioCount")
    @Getter
    @Builder
    public static class VlmScenarioCount {

        @Schema(description = "VLM 시나리오 코드", example = "PHN_001")
        private String code;

        @Schema(description = "해당 시나리오의 감지 카운트", example = "2")
        private long count;

        public static VlmScenarioCount of(String code, long count) {
            return VlmScenarioCount.builder().code(code).count(count).build();
        }
    }
}
