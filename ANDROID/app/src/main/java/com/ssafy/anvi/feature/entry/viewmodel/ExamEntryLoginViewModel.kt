package com.ssafy.anvi.feature.entry.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ssafy.anvi.feature.entry.data.repository.EntryAuthException
import com.ssafy.anvi.feature.entry.data.repository.EntryAuthRepository
import com.ssafy.anvi.feature.entry.data.repository.EntryAuthRepositoryImpl
import com.ssafy.anvi.feature.entry.data.session.ExamEntrySessionStore
import com.ssafy.anvi.feature.entry.model.ExamEntryLoginUiState
import com.ssafy.anvi.feature.entry.model.ExamEntrySession
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class ExamEntryLoginViewModel(
    private val repository: EntryAuthRepository = EntryAuthRepositoryImpl()
) : ViewModel() {

    private val _uiState = MutableStateFlow(ExamEntryLoginUiState())
    val uiState: StateFlow<ExamEntryLoginUiState> = _uiState.asStateFlow()

    fun login(accessUrl: String, pinCode: String, onSuccess: () -> Unit = {}) {
        if (_uiState.value.isLoading) return

        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isLoading = true,
                    errorCode = null,
                    errorMessage = null,
                )
            }

            repository.login(accessUrl, pinCode)
                .onSuccess { response ->
                    val session = ExamEntrySession(
                        accessToken = response.accessToken,
                        examineeId = response.examineeId,
                        examId = response.examId,
                        examTitle = response.examTitle,
                        scheduledStart = response.scheduledStart,
                        scheduledEnd = response.scheduledEnd,
                    )
                    ExamEntrySessionStore.save(session)

                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            errorCode = null,
                            errorMessage = null,
                            session = session,
                        )
                    }
                    onSuccess()
                }
                .onFailure { throwable ->
                    val errorCode = (throwable as? EntryAuthException)?.errorCode
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            errorCode = errorCode,
                            errorMessage = throwable.message ?: "로그인에 실패했습니다.",
                            session = null,
                        )
                    }
                }
        }
    }

    fun clearError() {
        _uiState.update { it.copy(errorCode = null, errorMessage = null) }
    }

    fun clearSession() {
        ExamEntrySessionStore.clear()
        _uiState.update {
            it.copy(
                isLoading = false,
                errorCode = null,
                errorMessage = null,
                session = null,
            )
        }
    }
}
