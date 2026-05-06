package com.ssafy.anvi.core.ai.posture

/**
 * PostureValidator 결과를 응시자 행동 가이드 멘트 1 개로 매핑한다.
 *
 * Story 3 — "자세 교정 실시간 가이드":
 *  - 부족한 항목이 여러 개여도 매 프레임 정확히 한 줄만 노출.
 *  - 우선순위 = "가장 먼저 고치는 게 다른 항목들의 전제가 되는 순서".
 *    예) 응시자 미검출이면 거리/각도 조정은 의미 없으므로 "자리에 앉아 주세요" 가 최우선.
 *  - 모든 게이트가 PASS 면 [Message.HoldSteady] 를 반환해 카운트다운 안내로 전환된다.
 */
object PostureGuide {

    enum class Message(val text: String) {
        SitDown("자리에 앉아 주세요"),
        HideOthers("주변 사람이 화면에 보이지 않도록 해 주세요"),
        MoveCloserToExaminee("카메라를 응시자 쪽으로 좀 더 가까이 두세요"),
        TiltDownForHead("카메라를 살짝 아래로 기울여 머리까지 보이게 해 주세요"),
        MoveAwayFromExaminee("카메라를 응시자에서 살짝 멀리 두세요"),
        AdjustAngleForLaptop("노트북이 같이 보이도록 카메라 각도를 조정해 주세요"),
        MoveCloserToLaptop("카메라를 노트북 쪽으로 조금 옮겨 주세요"),
        MoveAwayFromLaptop("카메라가 노트북에 너무 가깝습니다 — 살짝 멀리 두세요"),
        HoldSteady("좋습니다. 이대로 3초 유지해 주세요"),
    }

    /**
     * 우선순위에 따라 단 1 개의 가이드 멘트를 결정한다.
     *
     * 우선순위:
     *  1. 응시자 미검출        — 다른 검사의 전제이므로 최우선
     *  2. 다른 사람 동시 검출   — 부정행위 방지상 즉시 분리 필요
     *  3. 응시자 너무 작음     — 거리 조정으로 즉시 해결 가능
     *  4. 머리 잘림           — 각도 조정
     *  5. 응시자 너무 큼      — 거리 조정
     *  6. 노트북 미검출        — 응시자 통과 후 노트북 단계
     *  7. 노트북 너무 작음
     *  8. 노트북 너무 큼
     */
    fun pick(result: PostureValidator.Result): Message {
        if (result.allPassed) return Message.HoldSteady
        val reasons = result.failureReasons
        return when {
            PostureValidator.Reason.NO_EXAMINEE in reasons -> Message.SitDown
            PostureValidator.Reason.EXTRA_PERSON in reasons -> Message.HideOthers
            PostureValidator.Reason.EXAMINEE_TOO_SMALL in reasons -> Message.MoveCloserToExaminee
            PostureValidator.Reason.EXAMINEE_HEAD_CUT in reasons -> Message.TiltDownForHead
            PostureValidator.Reason.EXAMINEE_TOO_LARGE in reasons -> Message.MoveAwayFromExaminee
            PostureValidator.Reason.NO_LAPTOP in reasons -> Message.AdjustAngleForLaptop
            PostureValidator.Reason.LAPTOP_TOO_SMALL in reasons -> Message.MoveCloserToLaptop
            PostureValidator.Reason.LAPTOP_TOO_LARGE in reasons -> Message.MoveAwayFromLaptop
            // failureReasons 없는데 allPassed 도 false → 모듈 가드 미스. 일관된 fallback.
            else -> Message.HoldSteady
        }
    }
}
