package com.ssafy.anvi.core.ai

import android.content.Context
import android.util.Log
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import androidx.work.workDataOf

/**
 * WorkManager 가 호스팅하는 VLM 모델 다운로드 작업.
 *
 * - 앱 프로세스가 죽어도 OS 가 적절한 시점에 작업을 이어서 실행한다.
 * - 다운로드 실패 시 [Result.retry] 반환 → WorkManager 가 backoff 로 재시도.
 * - 진행률은 [setProgressAsync] 로 WorkManager Data 에 publish — 1% 단위 throttle 로 IPC 폭주 방지.
 *   포그라운드(랜딩 화면)는 [ModelPreloader.progress] 로 이를 구독해 진행률 표시.
 */
class ModelDownloadWorker(
    appContext: Context,
    params: WorkerParameters,
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        Log.d(TAG, "ModelDownloadWorker started (attempt=$runAttemptCount)")
        var lastReported = -1
        val ok = ModelDownloader.downloadModel(applicationContext) { progress ->
            if (progress != lastReported) {
                lastReported = progress
                setProgressAsync(workDataOf(KEY_PROGRESS to progress))
            }
        }
        return if (ok) {
            Log.d(TAG, "ModelDownloadWorker success")
            Result.success()
        } else {
            Log.w(TAG, "ModelDownloadWorker failed — schedule retry")
            Result.retry()
        }
    }

    companion object {
        const val KEY_PROGRESS = "progress"
        private const val TAG = "ModelDownloadWorker"
    }
}
