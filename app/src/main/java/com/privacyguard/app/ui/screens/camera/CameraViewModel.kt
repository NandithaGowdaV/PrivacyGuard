package com.privacyguard.app.ui.screens.camera

import androidx.lifecycle.ViewModel
import com.privacyguard.app.detection.OpticalFindingResult
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update

data class CameraUiState(
    val latestFindings: List<OpticalFindingResult> = emptyList(),
    val bestFindingsThisSession: List<OpticalFindingResult> = emptyList(),
    val flashlightOn: Boolean = false,
    val framesAnalyzed: Int = 0
)

class CameraViewModel : ViewModel() {
    private val _uiState = MutableStateFlow(CameraUiState())
    val uiState: StateFlow<CameraUiState> = _uiState

    fun onFrameAnalyzed(findings: List<OpticalFindingResult>) {
        _uiState.update { state ->
            val merged = (state.bestFindingsThisSession + findings)
                .groupBy { it.regionDescription }
                .map { (_, group) -> group.maxByOrNull { it.confidence }!! }
                .sortedByDescending { it.confidence }
                .take(5)
            state.copy(
                latestFindings = findings,
                bestFindingsThisSession = merged,
                framesAnalyzed = state.framesAnalyzed + 1
            )
        }
    }

    fun toggleFlashlight(): Boolean {
        val newValue = !_uiState.value.flashlightOn
        _uiState.update { it.copy(flashlightOn = newValue) }
        return newValue
    }
}
