package com.ssafy.anvi.web.domain.detection.type;

/**
 * 감지 로그 목록 조회의 verdict 필터 enum.
 *
 * - PENDING        — verdict IS NULL (미처리)
 * - CONFIRMED      — verdict = TRUE (부정 확정)
 * - FALSE_POSITIVE — verdict = FALSE (오탐 처리)
 */
public enum VerdictFilter {
    PENDING,
    CONFIRMED,
    FALSE_POSITIVE
}
