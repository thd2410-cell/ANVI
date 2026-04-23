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
    
    // 구글 드라이브 파일 ID
    private const val FILE_ID = "144T1APV4PldJVd66ffQGRDtT0W7kD4KH"
    // confirm=t 를 처음부터 포함하여 바이러스 검사 경고 페이지를 우회
    private const val DOWNLOAD_URL = "https://drive.usercontent.google.com/download?id=$FILE_ID&export=download&confirm=t"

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
