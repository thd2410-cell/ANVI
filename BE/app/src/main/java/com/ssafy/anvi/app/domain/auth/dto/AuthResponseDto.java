package com.ssafy.anvi.app.domain.auth.dto;

import com.ssafy.anvi.app.domain.exam.entity.Exam;
import io.swagger.v3.oas.annotations.media.Schema;

import java.time.LocalDateTime;

public class AuthResponseDto {

    // POST /api/v1/app/auth/login 응답 data
    @Schema(description = "PIN 로그인 응답", name = "AuthLoginResponse")
    public record Login(
            @Schema(description = "JWT 액세스 토큰")
            String accessToken,
            @Schema(description = "응시자 ID", example = "1")
            Integer examineeId,
            @Schema(description = "시험 ID", example = "7")
            Integer examId,
            @Schema(description = "시험 제목", example = "2026 상반기 모의고사")
            String examTitle,
            @Schema(description = "시험 시작 시각 (ISO 8601)", example = "2026-04-20T10:00:00Z")
            LocalDateTime scheduledStart,
            @Schema(description = "시험 종료 시각 (ISO 8601)", example = "2026-04-20T12:00:00Z")
            LocalDateTime scheduledEnd
    ) {
        public static Login of(String accessToken, Integer examineeId, Exam exam) {
            return new Login(accessToken, examineeId, exam.getId(), exam.getTitle(), exam.getScheduledStart(), exam.getScheduledEnd());
        }
    }
}
