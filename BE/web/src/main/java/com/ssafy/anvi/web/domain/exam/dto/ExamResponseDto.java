package com.ssafy.anvi.web.domain.exam.dto;

import com.ssafy.anvi.web.domain.exam.entity.Exam;
import com.ssafy.anvi.web.domain.exam.entity.ExamStatus;
import com.ssafy.anvi.web.domain.examinee.dto.ExamineeResponseDto;
import com.ssafy.anvi.web.domain.examinee.service.ExamineeBulkResult;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Builder;
import lombok.Getter;
import org.springframework.data.domain.Page;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

public class ExamResponseDto {

    @Schema(name = "ExamCreatedResponse")
    @Getter
    @Builder
    public static class Created {

        @Schema(description = "시험 ID", example = "1")
        private Integer examId;

        @Schema(description = "시험 제목", example = "2026년 1학기 중간고사")
        private String title;

        @Schema(description = "응시 진입 URL (baseUrl + /exam/{uuid})",
                example = "http://localhost:9090/exam/3b8c0b7a-...")
        private String accessUrl;

        @Schema(description = "생성 일시", example = "2026-04-24T10:00:00")
        private LocalDateTime createdAt;

        @Schema(description = "동시 등록 성공한 응시자 목록 (요청에 examinees 가 포함된 경우만 채워짐)",
                nullable = true)
        private List<ExamineeResponseDto.Created> examinees;

        @Schema(description = "동시 등록 중 실패한 응시자 항목 목록. 시험 자체는 commit 되었으며, 이 배열의 항목들만 등록되지 않았다. " +
                "프론트는 이 배열로 어느 행이 왜 실패했는지 사용자에게 표시할 수 있다.",
                nullable = true)
        private List<ExamineeFailure> examineeFailures;

        public static Created from(Exam exam, String baseUrl, ExamineeBulkResult bulk) {
            List<ExamineeResponseDto.Created> successResults =
                    (bulk == null || bulk.successes().isEmpty())
                            ? null
                            : bulk.successes().stream()
                                    .map(ExamineeResponseDto.Created::from)
                                    .toList();
            List<ExamineeFailure> failureResults =
                    (bulk == null || bulk.failures().isEmpty())
                            ? null
                            : bulk.failures().stream()
                                    .map(ExamineeFailure::from)
                                    .toList();
            return Created.builder()
                    .examId(exam.getId())
                    .title(exam.getTitle())
                    .accessUrl(toFullUrl(baseUrl, exam.getAccessUrl()))
                    .createdAt(exam.getCreatedAt())
                    .examinees(successResults)
                    .examineeFailures(failureResults)
                    .build();
        }
    }

    @Schema(name = "ExamineeFailureResponse")
    @Getter
    @Builder
    public static class ExamineeFailure {

        @Schema(description = "원본 요청 examinees 배열의 인덱스 (0-based)", example = "1")
        private Integer index;

        @Schema(description = "실패 항목의 이름", example = "이몽룡")
        private String name;

        @Schema(description = "실패 항목의 이메일", example = "lee@ssafy.com")
        private String email;

        @Schema(description = "실패 사유 ErrorCode", example = "EXAMINEE-006")
        private String errorCode;

        @Schema(description = "사용자에게 노출 가능한 한글 메시지", example = "해당 시험에 이미 등록된 이메일입니다.")
        private String message;

        public static ExamineeFailure from(ExamineeBulkResult.FailureItem item) {
            return ExamineeFailure.builder()
                    .index(item.index())
                    .name(item.name())
                    .email(item.email())
                    .errorCode(item.errorCode())
                    .message(item.message())
                    .build();
        }
    }

    @Schema(name = "ExamInfoResponse")
    @Getter
    @Builder
    public static class ExamInfo {

        @Schema(description = "시험 ID", example = "1")
        private Integer examId;

        @Schema(description = "시험 제목", example = "2026년 1학기 중간고사")
        private String title;

        @Schema(description = "시험 예정 시작 시각", example = "2026-05-01T09:00:00")
        private LocalDateTime scheduledStart;

        @Schema(description = "시험 예정 종료 시각", example = "2026-05-01T11:00:00")
        private LocalDateTime scheduledEnd;

        @Schema(description = "현재 상태 value 문자열", example = "SCHEDULED",
                allowableValues = {"SCHEDULED", "IN_PROGRESS", "COMPLETED", "CANCELLED"})
        private String currentStatus;

        @Schema(description = "현재 등록된 응시자 수", example = "0")
        private Integer examineeCount;

        public static ExamInfo from(Exam exam, String currentStatusValue, int examineeCount) {
            return ExamInfo.builder()
                    .examId(exam.getId())
                    .title(exam.getTitle())
                    .scheduledStart(exam.getScheduledStart())
                    .scheduledEnd(exam.getScheduledEnd())
                    .currentStatus(currentStatusValue)
                    .examineeCount(examineeCount)
                    .build();
        }
    }

    @Schema(name = "ExamListResponse")
    @Getter
    @Builder
    public static class ExamList {

        @Schema(description = "전체 시험 개수", example = "42")
        private long totalElements;

        @Schema(description = "전체 페이지 수", example = "3")
        private int totalPages;

        @Schema(description = "마지막 페이지 여부", example = "false")
        private boolean isLast;

        @Schema(description = "시험 목록")
        private List<ExamInfo> exams;

        public static ExamList from(Page<Exam> page, List<ExamInfo> items) {
            return ExamList.builder()
                    .totalElements(page.getTotalElements())
                    .totalPages(page.getTotalPages())
                    .isLast(page.isLast())
                    .exams(items)
                    .build();
        }
    }

    @Schema(name = "ExamDetailResponse")
    @Getter
    @Builder
    public static class Detail {

        @Schema(description = "시험 ID", example = "1")
        private Integer examId;

        @Schema(description = "시험 제목", example = "2026년 1학기 중간고사")
        private String title;

        @Schema(description = "시험 설명")
        private String description;

        @Schema(description = "응시 진입 URL", example = "http://localhost:9090/exam/3b8c0b7a-...")
        private String accessUrl;

        @Schema(description = "입장 허용 시작 시각")
        private LocalDateTime admissionStartAt;

        @Schema(description = "시험 예정 시작 시각")
        private LocalDateTime scheduledStart;

        @Schema(description = "시험 예정 종료 시각")
        private LocalDateTime scheduledEnd;

        @Schema(description = "시험 시간 (분)", example = "120")
        private Short durationMinutes;

        @Schema(description = "최대 응시자 수", example = "100")
        private Short maxExaminees;

        @Schema(description = "현재 상태 value 문자열", example = "SCHEDULED")
        private String currentStatus;

        @Schema(description = "생성 일시")
        private LocalDateTime createdAt;

        @Schema(description = "수정 일시")
        private LocalDateTime updatedAt;

        public static Detail from(Exam exam, String currentStatusValue, String baseUrl) {
            return Detail.builder()
                    .examId(exam.getId())
                    .title(exam.getTitle())
                    .description(exam.getDescription())
                    .accessUrl(toFullUrl(baseUrl, exam.getAccessUrl()))
                    .admissionStartAt(exam.getAdmissionStartAt())
                    .scheduledStart(exam.getScheduledStart())
                    .scheduledEnd(exam.getScheduledEnd())
                    .durationMinutes(exam.getDurationMinutes())
                    .maxExaminees(exam.getMaxExaminees())
                    .currentStatus(currentStatusValue)
                    .createdAt(exam.getCreatedAt())
                    .updatedAt(exam.getUpdatedAt())
                    .build();
        }
    }

    @Schema(name = "ExamUpdatedResponse")
    @Getter
    @Builder
    public static class Updated {

        @Schema(description = "시험 ID", example = "1")
        private Integer examId;

        @Schema(description = "수정 일시", example = "2026-04-24T10:30:00")
        private LocalDateTime modifiedAt;

        public static Updated from(Exam exam) {
            return Updated.builder()
                    .examId(exam.getId())
                    .modifiedAt(exam.getUpdatedAt())
                    .build();
        }
    }

    @Schema(name = "ExamMessageResponse")
    @Getter
    @Builder
    public static class Message {

        @Schema(description = "처리 결과 메시지", example = "시험이 삭제되었습니다.")
        private String message;

        public static Message of(String message) {
            return Message.builder().message(message).build();
        }
    }

    @Schema(name = "ExamStatusChangedResponse")
    @Getter
    @Builder
    public static class StatusChanged {

        @Schema(description = "시험 ID", example = "1")
        private Integer examId;

        @Schema(description = "변경된 상태 코드 (DB 저장값)", example = "EXM_PRG")
        private String statusCode;

        @Schema(description = "상태 변경 일시", example = "2026-05-01T09:00:00")
        private LocalDateTime changedAt;

        public static StatusChanged from(ExamStatus status) {
            return StatusChanged.builder()
                    .examId(status.getExam().getId())
                    .statusCode(status.getCode())
                    .changedAt(status.getChangedAt())
                    .build();
        }
    }

    @Schema(name = "ExamStatusHistoryItemResponse")
    @Getter
    @Builder
    public static class StatusHistoryItem {

        @Schema(description = "상태 이력 ID", example = "1")
        private Integer examStatusId;

        @Schema(description = "상태 코드", example = "EXM_SCH")
        private String code;

        @Schema(description = "상태 변경 일시", example = "2026-04-24T10:00:00")
        private LocalDateTime changedAt;

        public static StatusHistoryItem from(ExamStatus status) {
            return StatusHistoryItem.builder()
                    .examStatusId(status.getId())
                    .code(status.getCode())
                    .changedAt(status.getChangedAt())
                    .build();
        }
    }

    @Schema(name = "ExamStatusHistoryResponse")
    @Getter
    @Builder
    public static class StatusHistory {

        @Schema(description = "상태 이력 (최신순)")
        private List<StatusHistoryItem> statusHistory;

        public static StatusHistory of(List<StatusHistoryItem> items) {
            return StatusHistory.builder().statusHistory(items).build();
        }
    }

    @Schema(name = "ExamCalendarItemResponse")
    @Getter
    @Builder
    public static class CalendarItem {

        @Schema(description = "시험이 잡힌 날짜 (scheduledStart 기준)", example = "2026-05-01")
        private LocalDate date;

        @Schema(description = "그 날짜의 우선순위 최고 상태",
                example = "IN_PROGRESS",
                allowableValues = {"SCHEDULED", "IN_PROGRESS", "COMPLETED", "CANCELLED"})
        private String currentStatus;

        public static CalendarItem of(LocalDate date, String currentStatus) {
            return CalendarItem.builder()
                    .date(date)
                    .currentStatus(currentStatus)
                    .build();
        }
    }

    @Schema(name = "ExamCalendarResponse")
    @Getter
    @Builder
    public static class Calendar {

        @Schema(description = "조회 대상 년-월 (echo)", example = "2026-05")
        private String yearMonth;

        @Schema(description = "시험이 존재하는 날짜와 그 날의 대표 상태")
        private List<CalendarItem> items;

        public static Calendar of(String yearMonth, List<CalendarItem> items) {
            return Calendar.builder()
                    .yearMonth(yearMonth)
                    .items(items)
                    .build();
        }
    }

    @Schema(name = "ExamCursorListResponse")
    @Getter
    @Builder
    public static class ExamCursorList {

        @Schema(description = "시험 목록 (cursor 슬라이스)")
        private List<ExamInfo> items;

        @Schema(description = "다음 페이지 커서. 마지막 페이지면 null.", nullable = true,
                example = "MTcxNDU2OTYwMDAwMDo3")
        private String nextCursor;

        @Schema(description = "다음 페이지 존재 여부", example = "true")
        private boolean hasNext;

        public static ExamCursorList of(List<ExamInfo> items, String nextCursor) {
            return ExamCursorList.builder()
                    .items(items)
                    .nextCursor(nextCursor)
                    .hasNext(nextCursor != null)
                    .build();
        }
    }

    @Schema(name = "ExamDashboardResponse")
    @Getter
    @Builder
    public static class Dashboard {

        @Schema(description = "시험 헤더/일정 정보")
        private ExamSnapshot exam;

        @Schema(description = "응시자 상태별 카운트")
        private ExamineeCounts examineeCounts;

        @Schema(description = "감지 로그 통계")
        private DetectionCounts detectionCounts;

        public static Dashboard of(ExamSnapshot exam, ExamineeCounts examineeCounts,
                                   DetectionCounts detectionCounts) {
            return Dashboard.builder()
                    .exam(exam)
                    .examineeCounts(examineeCounts)
                    .detectionCounts(detectionCounts)
                    .build();
        }
    }

    @Schema(name = "ExamDashboardSnapshot")
    @Getter
    @Builder
    public static class ExamSnapshot {

        @Schema(description = "시험 ID", example = "10")
        private Integer examId;

        @Schema(description = "시험 제목", example = "SSAFY 알고리즘 테스트")
        private String title;

        @Schema(description = "시험 예정 시작 시각", example = "2026-04-28T14:00:00")
        private LocalDateTime scheduledStart;

        @Schema(description = "시험 예정 종료 시각", example = "2026-04-28T16:00:00")
        private LocalDateTime scheduledEnd;

        @Schema(description = "현재 상태 value 문자열", example = "IN_PROGRESS")
        private String currentStatus;

        public static ExamSnapshot of(Exam exam, String currentStatus) {
            return ExamSnapshot.builder()
                    .examId(exam.getId())
                    .title(exam.getTitle())
                    .scheduledStart(exam.getScheduledStart())
                    .scheduledEnd(exam.getScheduledEnd())
                    .currentStatus(currentStatus)
                    .build();
        }
    }

    @Schema(name = "ExamDashboardExamineeCounts")
    @Getter
    @Builder
    public static class ExamineeCounts {

        @Schema(description = "전체 응시자 수", example = "50")
        private long total;

        @Schema(description = "REGISTERED 상태 (TKR_REG)", example = "1")
        private long registered;

        @Schema(description = "CONNECTED 상태 (TKR_CON)", example = "45")
        private long connected;

        @Schema(description = "COMPLETED 상태 (TKR_CMP)", example = "0")
        private long completed;

        @Schema(description = "ABSENT 상태 (TKR_ABS)", example = "0")
        private long absent;

        @Schema(description = "연결 끊김 (DEV_DIS 응시자 수)", example = "0")
        private long disconnected;

        public static ExamineeCounts of(long total, long registered, long connected,
                                        long completed, long absent, long disconnected) {
            return ExamineeCounts.builder()
                    .total(total)
                    .registered(registered)
                    .connected(connected)
                    .completed(completed)
                    .absent(absent)
                    .disconnected(disconnected)
                    .build();
        }
    }

    @Schema(name = "ExamDashboardDetectionCounts")
    @Getter
    @Builder
    public static class DetectionCounts {

        @Schema(description = "감지 로그 총 개수", example = "7")
        private long total;

        @Schema(description = "부정행위 (detection_type=CHEATING)", example = "3")
        private long cheating;

        @Schema(description = "의심 (detection_type=SUSPICIOUS)", example = "4")
        private long suspicious;

        @Schema(description = "미처리", example = "5")
        private long pending;

        @Schema(description = "부정 확정", example = "1")
        private long confirmed;

        @Schema(description = "오탐 처리", example = "1")
        private long falsePositive;

        public static DetectionCounts of(long cheating, long suspicious,
                                         long pending, long confirmed, long falsePositive) {
            return DetectionCounts.builder()
                    .total(cheating + suspicious)
                    .cheating(cheating)
                    .suspicious(suspicious)
                    .pending(pending)
                    .confirmed(confirmed)
                    .falsePositive(falsePositive)
                    .build();
        }
    }

    /**
     * baseUrl이 trailing `/` 로 끝나든 말든 항상 단일 `/exam/{token}` 로 조립한다.
     * (예: "http://h" / "http://h/" 둘 다 "http://h/exam/{token}" 으로 정규화)
     */
    private static String toFullUrl(String baseUrl, String token) {
        if (token == null || token.isBlank()) return null;
        String normalized = (baseUrl != null && baseUrl.endsWith("/"))
                ? baseUrl.substring(0, baseUrl.length() - 1)
                : baseUrl;
        return normalized + "/exam/" + token;
    }
}
