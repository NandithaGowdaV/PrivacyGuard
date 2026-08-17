package com.privacyguard.app.ui.screens.scan

enum class ScanStage(val label: String) {
    PERMISSIONS("Verifying permissions"),
    BLUETOOTH("Bluetooth / BLE scan"),
    WIFI("Wireless environment analysis"),
    OPTICAL("Optical analysis"),
    THREAT("Threat assessment"),
    DONE("Complete")
}

data class ScanUiState(
    val isRunning: Boolean = false,
    val isDemoMode: Boolean = false,
    val currentStage: ScanStage = ScanStage.PERMISSIONS,
    val completedStages: Set<ScanStage> = emptySet(),
    val progressPercent: Int = 0,
    val statusMessage: String = "",
    val error: String? = null,
    val resultSessionId: Long? = null,
    val cancelled: Boolean = false
)
