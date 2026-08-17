package com.privacyguard.app.ui.screens.settings

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.privacyguard.app.PrivacyGuardApp
import com.privacyguard.app.util.AppPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

data class SettingsUiState(
    val demoModeEnabled: Boolean,
    val notificationsEnabled: Boolean,
    val scanSensitivity: Int
)

class SettingsViewModel(application: Application) : AndroidViewModel(application) {
    private val prefs = AppPreferences(application)
    private val repository = getApplication<PrivacyGuardApp>().scanRepository

    private val _uiState = MutableStateFlow(
        SettingsUiState(prefs.demoModeEnabled, prefs.notificationsEnabled, prefs.scanSensitivity)
    )
    val uiState: StateFlow<SettingsUiState> = _uiState

    fun setDemoMode(enabled: Boolean) {
        prefs.demoModeEnabled = enabled
        _uiState.value = _uiState.value.copy(demoModeEnabled = enabled)
    }

    fun setNotifications(enabled: Boolean) {
        prefs.notificationsEnabled = enabled
        _uiState.value = _uiState.value.copy(notificationsEnabled = enabled)
    }

    fun setSensitivity(level: Int) {
        prefs.scanSensitivity = level
        _uiState.value = _uiState.value.copy(scanSensitivity = level)
    }

    fun clearHistory() {
        viewModelScope.launch { repository.clearAllHistory() }
    }
}
