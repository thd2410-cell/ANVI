package com.ssafy.anvi.web.domain.detection.type;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

/**
 * AI 감지 유형 — detection_log.detection_type (VARCHAR(10), NOT NULL).
 */
@Getter
@RequiredArgsConstructor
public enum DetectionType {
    SUSPICIOUS("의심 행동"),
    CHEATING("부정행위 확정");

    private final String description;
}
