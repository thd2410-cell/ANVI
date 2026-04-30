package com.ssafy.anvi.feature.environment.presentation

/**
 * 360° 회전 도중 30°마다 한 장씩 캡처된 환경 스냅샷.
 *
 * **메모리 정책**: jpegBytes는 ARGB Bitmap 대신 **JPG 압축 ByteArray**로만 보관한다.
 * - 1280×720 ARGB 한 장 ≈ 3.7MB → 12장 = ~45MB (OOM 위험)
 * - JPG quality 80 ≈ 200~400KB → 12장 = ~3.6MB (안전)
 *
 * **저장 위치**: 앱 RAM(JVM 힙) 전용. 디스크/갤러리에 절대 쓰지 않음.
 * ViewModel.onCleared() 또는 reset() 시 즉시 GC 대상.
 *
 * @property jpegBytes JPG 압축 바이너리 (디코드는 사용하는 쪽에서 BitmapFactory로)
 * @property degree 캡처 시점의 누적 회전 각도 (30, 60, ..., 330, 360)
 * @property timestamp System.currentTimeMillis 기준 캡처 시각
 */
data class EnvironmentSnapshot(
    val jpegBytes: ByteArray,
    val degree: Int,
    val timestamp: Long,
) {
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is EnvironmentSnapshot) return false
        return degree == other.degree &&
            timestamp == other.timestamp &&
            jpegBytes.contentEquals(other.jpegBytes)
    }

    override fun hashCode(): Int {
        var result = jpegBytes.contentHashCode()
        result = 31 * result + degree
        result = 31 * result + timestamp.hashCode()
        return result
    }
}
