package com.ssafy.anvi.feature.identity.ocr.vm

import androidx.lifecycle.ViewModel
import com.ssafy.anvi.feature.identity.ocr.model.OcrResultUiState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class OcrResultViewModel : ViewModel() {
    private val _uiState = MutableStateFlow(OcrResultUiState())
    val uiState: StateFlow<OcrResultUiState> = _uiState.asStateFlow()
}
