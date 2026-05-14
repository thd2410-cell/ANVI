package com.ssafy.anvi.core.ai

import android.content.Context
import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL
import com.google.firebase.crashlytics.FirebaseCrashlytics

/**
 * Hugging Face Hub 에서 젬마 2.5GB 모델(.litertlm) 을 다운로드하는 유틸리티.
 * 파이어베이스 2GB 제한을 피하기 위해 앱 최초 실행 시 동적으로 다운로드합니다.
 *
 * 호스팅 이력: Google Drive → Hugging Face. Drive 는 일일 쿼터/confirm 토큰 정책 변경으로
 * 운영 단말 다수에 배포할 때 HTML 에러 페이지를 반환해 실패가 잦았음. HF 의 `resolve/main`
 * 엔드포인트는 LFS CDN 으로 리다이렉트되며, 공개 모델은 인증 없이 직접 다운로드 가능.
 */
object ModelDownloader {
    private const val TAG = "ModelDownloader"

    // 정상 모델은 ~2.5GB. 이보다 작으면 HTML 에러 페이지가 반환됐거나 중단된 다운로드.
    private const val MIN_VALID_SIZE = 2_000_000_000L

    // HF resolve URL — 호출 시 LFS CDN 으로 302 리다이렉트. instanceFollowRedirects=true 로 자동 추적.
    private const val DOWNLOAD_URL =
        "https://huggingface.co/litert-community/gemma-4-E2B-it-litert-lm/resolve/main/gemma-4-E2B-it.litertlm"

    suspend fun downloadModel(context: Context, onProgress: (Int) -> Unit): Boolean {
        return withContext(Dispatchers.IO) {
            try {
                val modelName = "gemma-4-E2B-it.litertlm"
                val destinationFile = File(context.filesDir, modelName)
                
                // 이미 존재하고 용량이 정상(2GB 이상)이면 스킵
                if (destinationFile.exists() && destinationFile.length() > MIN_VALID_SIZE) {
                    Log.d(TAG, "모델 파일이 이미 존재합니다.")
                    return@withContext true
                }

                Log.d(TAG, "모델 다운로드 시작: $DOWNLOAD_URL")

                val url = URL(DOWNLOAD_URL)
                val connection = url.openConnection() as HttpURLConnection
                connection.instanceFollowRedirects = true
                connection.connectTimeout = 30_000   // 30초 연결 타임아웃
                connection.readTimeout = 60_000      // 60초 읽기 타임아웃
                connection.connect()

                val responseCode = connection.responseCode
                if (responseCode != HttpURLConnection.HTTP_OK) {
                    throw IllegalStateException("서버 응답 에러: $responseCode")
                }

                // Drive 가 HTML 에러 페이지를 반환했는지 즉시 거절 — 본문을 받기 전에 헤더로 판별.
                // text/html 이면 모델 바이너리가 아니라 쿼터/confirm/권한 에러 페이지.
                val contentType = connection.contentType.orEmpty()
                if (contentType.contains("text/html", ignoreCase = true)) {
                    throw IllegalStateException(
                        "Drive 가 HTML 응답을 반환 (쿼터/권한/confirm 우회 실패). Content-Type=$contentType"
                    )
                }

                val totalSize = connection.contentLengthLong
                Log.d(TAG, "총 크기: $totalSize bytes (Content-Type=$contentType)")

                connection.inputStream.use { input ->
                    FileOutputStream(destinationFile).use { output ->
                        val buffer = ByteArray(8192)
                        var bytesRead: Int
                        var totalRead = 0L

                        while (input.read(buffer).also { bytesRead = it } != -1) {
                            output.write(buffer, 0, bytesRead)
                            totalRead += bytesRead
                            if (totalSize > 0) {
                                val progress = ((totalRead * 100) / totalSize).toInt()
                                onProgress(progress)
                            }
                        }
                    }
                }

                // 다운로드 끝나도 파일이 작으면 (HTML, 끊긴 다운로드 등) 모델로 인정 X.
                // 손상된 파일을 남겨두면 다음 부팅에서 "이미 존재"로 오판해 영영 재시도 안 됨 → 즉시 삭제.
                val finalSize = destinationFile.length()
                if (finalSize < MIN_VALID_SIZE) {
                    destinationFile.delete()
                    throw IllegalStateException(
                        "다운로드된 파일 크기 비정상: $finalSize bytes (< ${MIN_VALID_SIZE}). 손상 파일 삭제."
                    )
                }

                Log.d(TAG, "다운로드 완료: ${destinationFile.absolutePath} ($finalSize bytes)")
                true
            } catch (e: Exception) {
                Log.e(TAG, "다운로드 에러: ${e.message}")
                FirebaseCrashlytics.getInstance().recordException(e)
                false
            }
        }
    }
}
