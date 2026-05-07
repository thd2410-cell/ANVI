package com.ssafy.anvi.app.domain.detection.dto;

import com.ssafy.anvi.app.domain.detection.entity.DetectionLog;
import io.swagger.v3.oas.annotations.media.Schema;

import java.time.LocalDateTime;

public class DetectionResponseDto {
    @Schema(description = "감지 로그 전송 응답", name = "DetectionLogResponse")
    public record Save(
            @Schema(description = "생성된 감지 로그 ID", example = "101")
            Integer logId,

            @Schema(description = "서버 저장 일시 (ISO 8601)")
            LocalDateTime createdAt,

            @Schema(description = "S3 이미지 키 (업로드 실패 시 null)")
            String imageS3Key
    ) {
        public static Save from(DetectionLog log) {
            return new Save(log.getId(), log.getCreatedAt(), log.getImageUrl());
        }
    }
}
