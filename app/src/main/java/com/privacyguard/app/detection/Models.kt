package com.privacyguard.app.detection

/**
 * Shared, database-agnostic result models produced by each detection module.
 * These are mapped to Room entities by the repository once a scan session id exists.
 */

data class BleDeviceResult(
    val address: String,
    val name: String?,
    val rssi: Int,
    val manufacturerInfo: String?,
    val firstSeenMillis: Long,
    val lastSeenMillis: Long,
    val detectionCount: Int,
    val presenceDurationSeconds: Long,
    val isKnownDeviceType: Boolean,
    val suspicionScore: Int,
    val status: DeviceStatus,
    val isDemoDevice: Boolean = false
)

enum class DeviceStatus { NORMAL, REVIEW, SUSPICIOUS }

data class WifiObservationResult(
    val ssid: String?,
    val bssid: String?,
    val signalDbm: Int,
    val frequencyMHz: Int?,
    val securityType: String?,
    val isCurrentNetwork: Boolean,
    val isUnusual: Boolean,
    val reasonFlags: List<String>,
    val isDemoNetwork: Boolean = false
)

data class OpticalFindingResult(
    val confidence: Int,
    val regionDescription: String,
    val possibleExplanation: String,
    val evidenceImagePath: String?,
    val boxLeft: Float,
    val boxTop: Float,
    val boxRight: Float,
    val boxBottom: Float,
    val isDemoFinding: Boolean = false
)

/** One line item in the explainable risk-score breakdown, e.g. "+20 Unknown persistent BLE device". */
data class RiskFactor(
    val points: Int,
    val description: String
)

enum class RiskLevel(val label: String, val rangeLabel: String) {
    LOW("LOW RISK", "0-30"),
    SUSPICIOUS("SUSPICIOUS", "31-60"),
    HIGH("HIGH RISK", "61-100");

    companion object {
        fun fromScore(score: Int): RiskLevel = when {
            score <= 30 -> LOW
            score <= 60 -> SUSPICIOUS
            else -> HIGH
        }
    }
}

data class ThreatAssessmentResult(
    val bluetoothScore: Int,
    val wifiScore: Int,
    val opticalScore: Int,
    val persistenceScore: Int,
    val overallScore: Int,
    val riskLevel: RiskLevel,
    val factors: List<RiskFactor>,
    val suspiciousDeviceCount: Int
)
