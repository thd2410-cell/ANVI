package com.ssafy.anvi.feature.surroundings.sensor

/**
 * 사용자가 360° 환경 촬영 중 회전하는 방향.
 * 첫 의미있는 yaw 변화를 기준으로 한 번만 결정되고 그 후엔 고정된다.
 * 반대 방향 회전이 누적되면 부정 시도로 간주해 진행을 리셋한다.
 */
enum class Direction {
    /** Clockwise — 위에서 봤을 때 시계 방향 회전 (yaw 감소) */
    CW,
    /** Counter-Clockwise — 위에서 봤을 때 반시계 방향 회전 (yaw 증가) */
    CCW,
}
