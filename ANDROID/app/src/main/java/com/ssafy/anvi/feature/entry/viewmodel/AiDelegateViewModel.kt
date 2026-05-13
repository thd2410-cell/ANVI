package com.ssafy.anvi.feature.entry.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ssafy.anvi.feature.entry.data.repository.DevicePrecheckRepository
import com.ssafy.anvi.feature.entry.data.repository.DevicePrecheckRepositoryImpl
import com.ssafy.anvi.feature.entry.data.session.ExamEntrySessionStore
import kotlinx.coroutines.launch

/**
 * 시험 입장 직전 BE 에 실제 사용 중인 TFLite delegate (NPU/GPU/CPU) 를 알린다.
 *
 * - 호출 시점: 카메라 세팅 자세 교정 완료 → ExamWaiting 진입 직전 (ExamEntry 모드만).
 * - 정책: BE 가 보관하는 메타데이터 일뿐 사용자 흐름을 막지 않는다.
 *   네트워크 실패 시 로그만 남기고 다음 화면으로 진행한다.
 * - delegate 값: [com.ssafy.anvi.feature.monitoring.data.ObjectDetector.latestDelegate] 를 그대로 전달.
 *   ObjectDetector 가 NPU→CPU fallback 한 실제 결과값이 들어온다.
 */
class AiDelegateViewModel(
    private val repository: DevicePrecheckRepository = DevicePrecheckRepositoryImpl()
) : ViewModel() {

    fun updateAiDelegate(aiDelegate: String) {
        val session = ExamEntrySessionStore.session.value
        val accessToken = session?.accessToken?.takeIf { it.isNotBlank() } ?: run {
            Log.w(TAG, "ai-delegate skip: no access token")
            return
        }
        val deviceId = session.deviceId ?: run {
            Log.w(TAG, "ai-delegate skip: no deviceId")
            return
        }

        viewModelScope.launch {
            repository.updateAiDelegate(
                accessToken = accessToken,
                deviceId = deviceId,
                aiDelegate = aiDelegate
            ).onFailure { throwable ->
                Log.w(TAG, "ai-delegate update failed: ${throwable.message}")
            }
        }
    }

    companion object {
        private const val TAG = "AiDelegateVM"
    }
}
