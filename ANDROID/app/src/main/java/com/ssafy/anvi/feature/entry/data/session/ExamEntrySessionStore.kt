package com.ssafy.anvi.feature.entry.data.session

import com.ssafy.anvi.feature.entry.model.ExamEntrySession
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

object ExamEntrySessionStore {
    private val _session = MutableStateFlow<ExamEntrySession?>(null)
    val session: StateFlow<ExamEntrySession?> = _session.asStateFlow()

    fun save(session: ExamEntrySession) {
        _session.value = session
    }

    fun clear() {
        _session.value = null
    }

    fun updateDeviceRegistration(deviceId: Int, precheckId: Int) {
        val currentSession = _session.value ?: return
        _session.value = currentSession.copy(
            deviceId = deviceId,
            precheckId = precheckId
        )
    }
}
