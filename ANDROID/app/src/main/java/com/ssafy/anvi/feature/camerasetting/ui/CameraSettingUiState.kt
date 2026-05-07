package com.ssafy.anvi.feature.camerasetting.ui

import com.ssafy.anvi.core.ai.posture.PostureGuide
import com.ssafy.anvi.core.ai.posture.PostureValidator

/**
 * 사전점검 카메라 세팅 화면의 UI 상태.
 *
 * Story 2 — 매 프레임 자세 검증 결과 + 안정성 카운터 진행도를 화면에 노출한다.
 *
 * @property passedGates 직전 프레임에서 통과한 게이트 집합.
 * @property failureReasons 직전 프레임 거부 사유 (Story 3 의 가이드 멘트가 이 값을 우선순위 매핑).
 * @property examineeBbox 응시자 bbox (UI overlay 용).
 * @property laptopBbox 노트북 bbox (UI overlay 용).
 * @property stabilityProgress 안정성 카운터 0.0 ~ 1.0 진행도 (Story 4 의 프로그레스 바 입력).
 * @property stabilitySeconds 0.0 ~ 3.0 초 누적값 (디버그 / 보조 표시용).
 * @property isReady "다음" 버튼 활성화 여부. 한번 true 가 되면 sticky —
 *   사용자가 자리에 앉고 화면을 검토하는 동안 자세가 잠깐 흔들려도 유지된다.
 * @property guideMessage 매 프레임 우선순위로 결정되는 한 줄 가이드 멘트
 *   (Story 3 — failureReasons → 사용자 행동 가이드 변환). 모든 게이트 PASS 시 HoldSteady.
 */
data class CameraSettingUiState(
    val passedGates: Set<PostureValidator.Gate> = emptySet(),
    val failureReasons: List<PostureValidator.Reason> = emptyList(),
    val examineeBbox: PostureValidator.BBox? = null,
    val laptopBbox: PostureValidator.BBox? = null,
    val stabilityProgress: Float = 0f,
    val stabilitySeconds: Float = 0f,
    val isReady: Boolean = false,
    val guideMessage: PostureGuide.Message? = null,
) {
    /** 직전 프레임에서 5 개 게이트가 모두 PASS 였는지. */
    val allGatesPassed: Boolean
        get() = passedGates.size == PostureValidator.Gate.values().size

    /**
     * 화면 체크리스트의 "응시자 상체" 항목.
     * 응시자 검출 + 상체 충분 + 머리 안 잘림 모두 통과 시 ✅
     */
    val isExamineeUpperOk: Boolean
        get() = PostureValidator.Gate.EXAMINEE_DETECTED in passedGates &&
            PostureValidator.Gate.EXAMINEE_HEIGHT in passedGates &&
            PostureValidator.Gate.EXAMINEE_HEAD_VISIBLE in passedGates

    /**
     * 화면 체크리스트의 "노트북" 항목.
     * 노트북 검출 + 노트북 면적 적절 모두 통과 시 ✅
     */
    val isLaptopOk: Boolean
        get() = PostureValidator.Gate.LAPTOP_DETECTED in passedGates &&
            PostureValidator.Gate.LAPTOP_AREA in passedGates

    /**
     * 화면 체크리스트의 "안정성" 항목.
     * 카운터가 3 초에 도달 (progress >= 1.0) 했을 때 ✅
     */
    val isStabilityOk: Boolean
        get() = stabilityProgress >= 1f
}
