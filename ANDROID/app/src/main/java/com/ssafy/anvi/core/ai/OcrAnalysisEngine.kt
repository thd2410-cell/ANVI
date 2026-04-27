package com.ssafy.anvi.core.ai

import android.graphics.Bitmap
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.korean.KoreanTextRecognizerOptions
import kotlinx.coroutines.tasks.await

/**
 * ML Kit Text Recognition을 사용하여 이미지에서 원시 텍스트를 추출하는 엔진
 */
class OcrAnalysisEngine {
    // 한국어 및 영문을 함께 지원하는 한국어 특화 Recognizer
    private val recognizer = TextRecognition.getClient(KoreanTextRecognizerOptions.Builder().build())

    /**
     * Bitmap 이미지에서 텍스트를 추출하여 전체 String으로 반환 (비동기)
     */
    suspend fun extractText(bitmap: Bitmap, rotationDegrees: Int = 0): String {
        return try {
            val image = InputImage.fromBitmap(bitmap, rotationDegrees)
            val result = recognizer.process(image).await()
            result.text
        } catch (e: Exception) {
            "OCR 추출 중 오류가 발생했습니다: ${e.message}"
        }
    }
}
