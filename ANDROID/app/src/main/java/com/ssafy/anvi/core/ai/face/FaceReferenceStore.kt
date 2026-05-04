package com.ssafy.anvi.core.ai.face

object FaceReferenceStore {
    @Volatile
    var embedding: FloatArray? = null

    // 추출 실패 시 사유를 화면 디버그 패널에 노출하기 위해 보관 — Logcat 없이도 진단 가능.
    @Volatile
    var lastFailureReason: String? = null

    fun clear() {
        embedding = null
        lastFailureReason = null
    }

    fun markSuccess() {
        lastFailureReason = null
    }

    fun markFailure(reason: String) {
        lastFailureReason = reason
        embedding = null
    }
}
