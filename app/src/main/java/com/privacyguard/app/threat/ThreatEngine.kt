package com.privacyguard.app.threat

import com.privacyguard.app.detection.*

/**
 * Central Threat Analysis Engine. Combines Bluetooth, Wi-Fi and Optical module output
 * into one explainable, deterministic 0-100 risk score. Purely rule-based today; the
 * inputs/outputs of [assess] are a stable interface an ML model could later implement
 * without changing any caller — see README "Architecture" for the extension point.
 */
object ThreatEngine {

    fun assess(
        bleDevices: List<BleDeviceResult>,
        wifiObservations: List<WifiObservationResult>,
        opticalFindings: List<OpticalFindingResult>
    ): ThreatAssessmentResult {
        val factors = mutableListOf<RiskFactor>()

        // --- Bluetooth sub-score ---
        var bluetoothScore = 0
        val suspiciousBle = bleDevices.filter { it.status == DeviceStatus.SUSPICIOUS }
        val reviewBle = bleDevices.filter { it.status == DeviceStatus.REVIEW }
        suspiciousBle.forEach { device ->
            val points = 20
            bluetoothScore += points
            factors += RiskFactor(points, "Suspicious BLE device (${device.name ?: device.address})")
        }
        if (reviewBle.isNotEmpty()) {
            val points = min(reviewBle.size * 6, 18)
            bluetoothScore += points
            factors += RiskFactor(points, "${reviewBle.size} BLE device(s) flagged for review")
        }
        val persistentDevices = bleDevices.filter { it.presenceDurationSeconds >= 180 }
        if (persistentDevices.isNotEmpty()) {
            val points = 15
            bluetoothScore += points
            factors += RiskFactor(points, "Persistent unknown BLE device detected")
        }
        bluetoothScore = bluetoothScore.coerceIn(0, 100)

        // --- Wi-Fi sub-score ---
        var wifiScore = 0
        val unusualNetworks = wifiObservations.filter { it.isUnusual }
        unusualNetworks.forEach { net ->
            val points = when {
                "open_security" in net.reasonFlags -> 15
                "hidden_ssid" in net.reasonFlags -> 10
                else -> 8
            }
            wifiScore += points
            factors += RiskFactor(points, "Unusual network observation (${net.ssid ?: net.bssid ?: "hidden"})")
        }
        wifiScore = wifiScore.coerceIn(0, 100)

        // --- Optical sub-score ---
        var opticalScore = 0
        opticalFindings.forEach { finding ->
            val points = (finding.confidence * 0.35).toInt().coerceAtLeast(6)
            opticalScore += points
            factors += RiskFactor(points, "Optical reflection candidate (${finding.regionDescription}, ${finding.confidence}% confidence)")
        }
        opticalScore = opticalScore.coerceIn(0, 100)

        // --- Persistence sub-score (cross-module signal: same suspicious device keeps reappearing) ---
        val persistenceScore = (persistentDevices.size * 20 + suspiciousBle.size * 10).coerceIn(0, 100)

        // --- Weighted overall score ---
        val overall = (
            bluetoothScore * 0.35 +
                wifiScore * 0.20 +
                opticalScore * 0.30 +
                persistenceScore * 0.15
            ).toInt().coerceIn(0, 100)

        val suspiciousDeviceCount = suspiciousBle.size + unusualNetworks.size + opticalFindings.count { it.confidence >= 60 }

        return ThreatAssessmentResult(
            bluetoothScore = bluetoothScore,
            wifiScore = wifiScore,
            opticalScore = opticalScore,
            persistenceScore = persistenceScore,
            overallScore = overall,
            riskLevel = RiskLevel.fromScore(overall),
            factors = factors.sortedByDescending { it.points },
            suspiciousDeviceCount = suspiciousDeviceCount
        )
    }

    private fun min(a: Int, b: Int) = if (a < b) a else b
}
