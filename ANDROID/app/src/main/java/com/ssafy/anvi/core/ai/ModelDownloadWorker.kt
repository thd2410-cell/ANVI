package com.ssafy.anvi.core.ai

import android.content.Context
import android.util.Log
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters

/**
 * WorkManager 가 호스팅하는 VLM 모델 다운로드 작업.
 *
 * - 앱 프로세스가 죽어도 OS 가 적절한 시점에 작업을 이어서 실행한다.
 * - 다운로드 실패 시 [Result.retry] 반환 → WorkManager 가 backoff 로 재시도.
 * - 진행률 UI 는 의도적으로 노출하지 않음 (백그라운드 작업).
 */
class ModelDownloadWorker(
    appContext: Context,
    params: WorkerParameters,
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        Log.d(TAG, "ModelDownloadWorker started (attempt=$runAttemptCount)")
        val ok = ModelDownloader.downloadModel(applicationContext) { /* silent */ }
        return if (ok) {
            Log.d(TAG, "ModelDownloadWorker success")
            Result.success()
        } else {
            Log.w(TAG, "ModelDownloadWorker failed — schedule retry")
            Result.retry()
        }
    }

    private companion object {
        const val TAG = "ModelDownloadWorker"
    }
}
