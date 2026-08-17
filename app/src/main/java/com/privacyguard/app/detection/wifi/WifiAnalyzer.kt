package com.privacyguard.app.detection.wifi

import android.content.Context
import android.net.wifi.WifiManager
import com.privacyguard.app.detection.WifiObservationResult
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume

/**
 * WIRELESS ENVIRONMENT ANALYSIS
 *
 * IMPORTANT / HONEST LIMITATION: Android does not expose a general-purpose RF
 * spectrum analyzer to apps. This module only reads what WifiManager legitimately
 * exposes: nearby Wi-Fi scan results (SSID/BSSID/signal/frequency/security where the
 * OS permits) and the currently connected network. On Android 8.1+ scan results are
 * additionally throttled by the OS (a few scans per 2 minutes), and on API < 33
 * a granted location permission is required by the platform for SSID/BSSID visibility
 * — that is an Android OS restriction, not something this app uses for tracking.
 */
sealed class WifiScanState {
    object Scanning : WifiScanState()
    data class Complete(val observations: List<WifiObservationResult>) : WifiScanState()
    data class Unavailable(val reason: String) : WifiScanState()
}

class WifiAnalyzer(private val context: Context) {

    private val wifiManager: WifiManager? =
        context.applicationContext.getSystemService(Context.WIFI_SERVICE) as? WifiManager

    fun isWifiSupported(): Boolean = wifiManager != null
    fun isWifiEnabled(): Boolean = wifiManager?.isWifiEnabled == true

    suspend fun analyze(hasPermission: Boolean): WifiScanState {
        val wm = wifiManager ?: return WifiScanState.Unavailable("This device does not support Wi-Fi.")
        if (!hasPermission) {
            return WifiScanState.Unavailable("Location/Wi-Fi permission not granted — required by Android to read nearby network details.")
        }
        if (!wm.isWifiEnabled) {
            return WifiScanState.Unavailable("Wi-Fi is currently disabled. Enable Wi-Fi to perform wireless environment analysis.")
        }

        val currentSsid = try {
            wm.connectionInfo?.ssid?.trim('"')
        } catch (_: SecurityException) { null }

        val scanResults = try {
            triggerScanAndAwaitResults(wm)
        } catch (_: SecurityException) {
            return WifiScanState.Unavailable("Wi-Fi scan permission was denied by the system.")
        }

        if (scanResults.isEmpty()) {
            return WifiScanState.Unavailable("No nearby Wi-Fi networks were reported by the system. This can happen due to Android's scan throttling — try again shortly.")
        }

        val observations = scanResults.map { result ->
            val ssid = result.SSID?.takeIf { it.isNotBlank() }
            val security = classifySecurity(result.capabilities)
            val isCurrent = ssid != null && ssid == currentSsid
            val reasons = mutableListOf<String>()
            if (ssid.isNullOrBlank()) reasons += "hidden_ssid"
            if (security == "Open") reasons += "open_security"
            if (result.level >= -45) reasons += "unusually_strong_signal"

            WifiObservationResult(
                ssid = ssid,
                bssid = result.BSSID,
                signalDbm = result.level,
                frequencyMHz = try { result.frequency } catch (_: Exception) { null },
                securityType = security,
                isCurrentNetwork = isCurrent,
                isUnusual = reasons.isNotEmpty(),
                reasonFlags = reasons
            )
        }.sortedByDescending { it.signalDbm }

        return WifiScanState.Complete(observations)
    }

    private fun classifySecurity(capabilities: String?): String {
        if (capabilities == null) return "Unknown"
        return when {
            capabilities.contains("WPA3") -> "WPA3"
            capabilities.contains("WPA2") -> "WPA2"
            capabilities.contains("WPA") -> "WPA"
            capabilities.contains("WEP") -> "WEP"
            else -> "Open"
        }
    }

    /**
     * Requests a fresh scan where the OS allows it, then reads current scan results.
     * On modern Android this call may be throttled/ignored by the platform; in that
     * case we simply fall back to the most recent cached scan results, which is the
     * standard, honest behavior for apps using this API.
     */
    private suspend fun triggerScanAndAwaitResults(wm: WifiManager) =
        suspendCancellableCoroutine<List<android.net.wifi.ScanResult>> { cont ->
            try {
                wm.startScan()
            } catch (_: Exception) {
                // Ignored — we still fall back to getScanResults() below.
            }
            // Android throttles scan broadcasts; a short settle delay then reading
            // getScanResults() (last known results) is the pragmatic, documented approach.
            android.os.Handler(context.mainLooper).postDelayed({
                val results = try { wm.scanResults ?: emptyList() } catch (_: SecurityException) { emptyList() }
                if (cont.isActive) cont.resume(results)
            }, 1200)
        }
}
