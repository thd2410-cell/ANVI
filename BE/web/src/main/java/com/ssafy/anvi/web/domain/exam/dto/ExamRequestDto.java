package com.ssafy.anvi.web.domain.exam.dto;

import com.ssafy.anvi.web.domain.examinee.dto.ExamineeRequestDto;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.List;

public class ExamRequestDto {

    @Schema(name = "ExamCreateRequest")
    @Getter
    @NoArgsConstructor
    public static class Create {

        @Schema(description = "시험 제목", example = "2026년 1학기 중간고사")
        @NotBlank(message = "시험 제목은 필수입니다.")
        @Size(max = 50, message = "시험 제목은 50자 이하여야 합니다.")
        private String title;

        @Schema(description = "시험 설명", example = "모든 수험생은 신분증을 지참해주세요.")
        private String description;

        @Schema(description = "입장 허용 시작 시각", example = "2026-05-01T08:30:00")
        private LocalDateTime admissionStartAt;

        @Schema(description = "시험 예정 시작 시각", example = "2026-05-01T09:00:00")
        @NotNull(message = "시험 시작 시각은 필수입니다.")
        private LocalDateTime scheduledStart;

        @Schema(description = "시험 예정 종료 시각", example = "2026-05-01T11:00:00")
        @NotNull(message = "시험 종료 시각은 필수입니다.")
        private LocalDateTime scheduledEnd;

        @Schema(description = "시험 시간 (분)", example = "120")
        @Min(value = 1, message = "시험 시간은 1분 이상이어야 합니다.")
        private Short durationMinutes;

        @Schema(description = "최대 응시자 수", example = "100")
        @NotNull(message = "최대 응시자 수는 필수입니다.")
        @Min(value = 1, message = "최대 응시자 수는 1명 이상이어야 합니다.")
        private Short maxExaminees;

        @Schema(description = "동시 등록할 응시자 목록 (Optional). 한 명이라도 실패하면 시험 생성도 롤백.",
                nullable = true)
        @Valid
        private List<ExamineeRequestDto.Register> examinees;
    }

    @Schema(name = "ExamUpdateRequest")
    @Getter
    @NoArgsConstructor
    public static class Update {

        @Schema(description = "시험 제목", example = "2026년 1학기 중간고사 (수정)")
        @Size(max = 50, message = "시험 제목은 50자 이하여야 합니다.")
        // null 은 "수정 안 함"이므로 통과시키되, 값이 들어왔다면 공백만은 거부.
        // @Pattern 은 null 일 때 자동 통과하는 표준 동작을 활용.
        @Pattern(regexp = ".*\\S.*", message = "시험 제목은 공백만으로 구성될 수 없습니다.")
        private String title;

        @Schema(description = "시험 설명", example = "좌석표를 사전 확인하세요.")
        private String description;

        @Schema(description = "입장 허용 시작 시각", example = "2026-05-01T09:30:00")
        private LocalDateTime admissionStartAt;

        @Schema(description = "시험 예정 시작 시각", example = "2026-05-01T10:00:00")
        private LocalDateTime scheduledStart;

        @Schema(description = "시험 예정 종료 시각", example = "2026-05-01T12:00:00")
        private LocalDateTime scheduledEnd;

        @Schema(description = "시험 시간 (분)", example = "120")
        @Min(value = 1, message = "시험 시간은 1분 이상이어야 합니다.")
        private Short durationMinutes;

        @Schema(description = "최대 응시자 수", example = "150")
        @Min(value = 1, message = "최대 응시자 수는 1명 이상이어야 합니다.")
        private Short maxExaminees;
    }

    @Schema(name = "ExamChangeStatusRequest")
    @Getter
    @NoArgsConstructor
    public static class ChangeStatus {

        @Schema(description = "전환할 시험 상태 코드", example = "EXM_PRG",
                allowableValues = {"EXM_SCH", "EXM_PRG", "EXM_CMP", "EXM_CAN"})
        @NotBlank(message = "상태 코드는 필수입니다.")
        @Pattern(regexp = "^EXM_[A-Z]{3}$", message = "상태 코드 형식이 올바르지 않습니다.")
        private String code;
    }
}
