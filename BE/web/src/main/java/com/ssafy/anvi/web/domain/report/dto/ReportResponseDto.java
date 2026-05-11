package com.ssafy.anvi.web.domain.report.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Builder;
import lombok.Getter;

import java.time.LocalDateTime;

public class ReportResponseDto {

    /**
     * 리포트 일괄 발송 작업 시작 응답.
     * dispatchedCount 는 reportMailDispatcher.dispatch 호출이 throw 없이 완료된 응시자 수.
     * @Async 라 enqueue 성공 = 카운트 — 실제 SMTP 발송 성공 여부와 무관. PDF 생성 실패 응시자는 미포함.
     */
    @Schema(name = "ReportDispatchedResponse")
    @Getter
    @Builder
    public static class Dispatched {

        @Schema(description = "시험 ID", example = "5")
        private Integer examId;

        @Schema(description = "큐잉(디스패치 시도) 성공한 응시자 수. 실제 SMTP 발송 성공 여부와 무관.",
                example = "48")
        private Integer dispatchedCount;

        @Schema(description = "작업 시작 시각", example = "2026-04-20T16:30:00")
        private LocalDateTime startedAt;

        public static Dispatched of(Integer examId, int count, LocalDateTime startedAt) {
            return Dispatched.builder()
                    .examId(examId)
                    .dispatchedCount(count)
                    .startedAt(startedAt)
                    .build();
        }
    }
}
