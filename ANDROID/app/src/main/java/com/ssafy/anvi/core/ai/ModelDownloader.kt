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
 * 구글 드라이브나 외부 서버에서 젬마 2.5GB 모델을 다운로드하는 유틸리티.
 * 파이어베이스 2GB 제한을 피하기 위해 앱 최초 실행 시 동적으로 다운로드합니다.
 */
object ModelDownloader {
    private const val TAG = "ModelDownloader"
    
    // 유저가 제공한 구글 드라이브 링크의 파일 ID
    private const val FILE_ID = "144T1APV4PldJVd66ffQGRDtT0W7kD4KH"
    private const val DOWNLOAD_URL = "https://drive.google.com/uc?export=download&id=$FILE_ID"

    suspend fun downloadModel(context: Context, onProgress: (Int) -> Unit): Boolean {
        return withContext(Dispatchers.IO) {
            try {
                val modelName = "gemma-4-E2B-it.litertlm"
                val destinationFile = File(context.filesDir, modelName)
                
                // 이미 존재하고 용량이 정상(2GB 이상)이면 스킵
                if (destinationFile.exists() && destinationFile.length() > 2_000_000_000L) {
                    Log.d(TAG, "모델 파일이 이미 존재합니다.")
                    return@withContext true
                }

                Log.d(TAG, "모델 다운로드 시작: $DOWNLOAD_URL")
                
                var url = URL(DOWNLOAD_URL)
                var connection = url.openConnection() as HttpURLConnection
                connection.instanceFollowRedirects = true
                
                // 구글 드라이브 대용량 파일 경고 페이지 대응 (confirm 토큰 처리)
                var responseCode = connection.responseCode
                if (responseCode == HttpURLConnection.HTTP_OK) {
                    val contentType = connection.contentType
                    if (contentType != null && contentType.contains("text/html")) {
                        // HTML 내용을 읽으면서 스트림이 닫히므로, 무조건 새로운 연결이 필요함
                        val htmlContent = connection.inputStream.bufferedReader().use { it.readText() }
                        // 정규식을 더 넓게 잡음 (href="...confirm=xxx..." 또는 form input 등)
                        var confirmToken = "confirm=([^&\"' ]+)".toRegex().find(htmlContent)?.groupValues?.get(1)
                        
                        // 토큰을 못 찾았을 경우, 대용량 파일의 기본값인 't' 시도
                        if (confirmToken == null && htmlContent.contains("confirm=")) {
                            confirmToken = "t"
                        }

                        if (confirmToken != null) {
                            Log.d(TAG, "Confirm 토큰 적용: $confirmToken")
                            url = URL("$DOWNLOAD_URL&confirm=$confirmToken")
                            connection = url.openConnection() as HttpURLConnection
                            connection.instanceFollowRedirects = true
                            connection.connect()
                        } else {
                            // 로그에 HTML 일부를 남겨서 원인 분석 보조
                            val snippet = if (htmlContent.length > 200) htmlContent.substring(0, 200) else htmlContent
                            Log.e(TAG, "HTML 분석 실패 ($snippet)")
                            throw IllegalStateException("다운로드 토큰 추출 실패. 공유 권한이나 링크를 다시 확인하세요.")
                        }
                    }
                }

                val totalSize = connection.contentLengthLong
                Log.d(TAG, "총 크기: $totalSize bytes")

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
                
                Log.d(TAG, "다운로드 완료: ${destinationFile.absolutePath}")
                true
            } catch (e: Exception) {
                Log.e(TAG, "다운로드 에러: ${e.message}")
                FirebaseCrashlytics.getInstance().recordException(e)
                false
            }
        }
    }
}
