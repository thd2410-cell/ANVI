package com.ssafy.anvi.web.domain.detection.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.NoArgsConstructor;

public class DetectionLogRequestDto {

    @Schema(name = "DetectionLogUpdateVerdictRequest")
    @Getter
    @NoArgsConstructor
    public static class UpdateVerdict {

        @Schema(description = "최종 판정 (true=부정행위 확정, false=오탐 처리)", example = "true")
        @NotNull(message = "verdict 는 필수입니다.")
        private Boolean verdict;
    }
}
