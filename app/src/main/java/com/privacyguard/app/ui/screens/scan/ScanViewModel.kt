package com.privacyguard.app.ui.screens.scan

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.privacyguard.app.PrivacyGuardApp
import com.privacyguard.app.detection.*
import com.privacyguard.app.detection.bluetooth.BleScanner
import com.privacyguard.app.detection.bluetooth.BleScanState
import com.privacyguard.app.detection.wifi.WifiAnalyzer
import com.privacyguard.app.detection.wifi.WifiScanState
import com.privacyguard.app.permissions.PermissionManager
import com.privacyguard.app.util.AlertNotifier
import com.privacyguard.app.util.AppPreferences
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * Orchestrates MODULE 2 — Security Scan. Drives real BLE + Wi-Fi module execution and
 * (optionally) accepts optical findings captured by the dedicated Camera screen, then
 * hands everything to the Threat Analysis Engine and persists the session via the repository.
 */
class ScanViewModel(application: Application) : AndroidViewModel(application) {

    private val app get() = getApplication<PrivacyGuardApp>()
    private val repository = app.scanRepository
    private val prefs = AppPreferences(app)
    private val bleScanner = BleScanner(app)
    private val wifiAnalyzer = WifiAnalyzer(app)

    private val _uiState = MutableStateFlow(ScanUiState())
    val uiState: StateFlow<ScanUiState> = _uiState

    private var bleResults: List<BleDeviceResult> = emptyList()
    private var wifiResults: List<WifiObservationResult> = emptyList()
    private var opticalResults: List<OpticalFindingResult> = emptyList()
    private var scanJob: Job? = null

    fun setOpticalFindings(findings: List<OpticalFindingResult>) {
        opticalResults = findings
    }

    fun cancelScan() {
        scanJob?.cancel()
        _uiState.value = ScanUiState(cancelled = true)
    }

    fun reset() {
        bleResults = emptyList()
        wifiResults = emptyList()
        opticalResults = emptyList()
        _uiState.value = ScanUiState()
    }

    fun startScan(
        demoMode: Boolean,
        hasBluetoothPermission: Boolean,
        hasWifiPermission: Boolean,
        locationLabel: String?
    ) {
        scanJob?.cancel()
        scanJob = viewModelScope.launch {
            _uiState.value = ScanUiState(isRunning = true, isDemoMode = demoMode, currentStage = ScanStage.PERMISSIONS, progressPercent = 5)

            markStageComplete(ScanStage.PERMISSIONS, ScanStage.BLUETOOTH, 15, "Permissions verified")

            // --- Bluetooth stage ---
            if (demoMode) {
                bleResults = DemoDataProvider.demoBleDevices(System.currentTimeMillis())
            } else {
                bleScanner.scan(durationMillis = 6000, hasPermission = hasBluetoothPermission).collect { state ->
                    when (state) {
                        is BleScanState.Progress -> _uiState.update {
                            it.copy(statusMessage = "Found ${state.devicesFound} nearby BLE device(s)...")
                        }
                        is BleScanState.Complete -> bleResults = state.devices
                        is BleScanState.Unavailable -> {
                            bleResults = emptyList()
                            _uiState.update { it.copy(statusMessage = state.reason) }
                        }
                    }
                }
            }
            markStageComplete(ScanStage.BLUETOOTH, ScanStage.WIFI, 45, "Bluetooth scan completed")

            // --- Wi-Fi stage ---
            if (demoMode) {
                wifiResults = DemoDataProvider.demoWifiObservations()
            } else {
                when (val state = wifiAnalyzer.analyze(hasWifiPermission)) {
                    is WifiScanState.Complete -> wifiResults = state.observations
                    is WifiScanState.Unavailable -> {
                        wifiResults = emptyList()
                        _uiState.update { it.copy(statusMessage = state.reason) }
                    }
                    WifiScanState.Scanning -> Unit
                }
            }
            markStageComplete(ScanStage.WIFI, ScanStage.OPTICAL, 70, "Wireless environment analysis completed")

            // --- Optical stage ---
            // Optical findings are supplied by the Camera screen via setOpticalFindings()
            // before this scan is started, or left empty if the user skipped the optional
            // camera step. Demo mode always supplies representative demo findings.
            if (demoMode) {
                opticalResults = DemoDataProvider.demoOpticalFindings()
            }
            markStageComplete(ScanStage.OPTICAL, ScanStage.THREAT, 88, "Optical analysis stage complete")

            // --- Threat assessment + persistence ---
            val sessionId = repository.saveScan(
                isDemoMode = demoMode,
                locationLabel = locationLabel,
                bleDevices = bleResults,
                wifiObservations = wifiResults,
                opticalFindings = opticalResults
            )

            val detail = repository.getSessionDetail(sessionId)
            if (detail != null && prefs.notificationsEnabled && detail.session.riskLevel != "LOW") {
                AlertNotifier.notifySuspicious(app, detail.session.riskLevel, detail.session.overallRiskScore)
            }

            _uiState.update {
                it.copy(
                    isRunning = false,
                    currentStage = ScanStage.DONE,
                    completedStages = it.completedStages + ScanStage.THREAT + ScanStage.DONE,
                    progressPercent = 100,
                    statusMessage = "Scan complete",
                    resultSessionId = sessionId
                )
            }
        }
    }

    private suspend fun markStageComplete(finished: ScanStage, next: ScanStage, progress: Int, message: String) {
        _uiState.update {
            it.copy(
                currentStage = next,
                completedStages = it.completedStages + finished,
                progressPercent = progress,
                statusMessage = message
            )
        }
    }

    fun requiredBluetoothPermissions() = PermissionManager.bluetoothPermissions()
    fun requiredWifiPermissions() = PermissionManager.wifiPermissions()
}
