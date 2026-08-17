package com.privacyguard.app.detection.bluetooth

import com.privacyguard.app.detection.DeviceStatus

/**
 * Deterministic, rule-based suspicion scoring for a single BLE device observation.
 * No randomness is used — the same inputs always produce the same score, and every
 * contributing factor is returned so the UI can show the user *why* a score was given.
 */
object BleSuspicionCalculator {

    data class Input(
        val name: String?,
        val rssi: Int,
        val detectionCount: Int,
        val presenceDurationSeconds: Long,
        val isKnownDeviceType: Boolean,
        val hasManufacturerInfo: Boolean
    )

    data class Output(val score: Int, val status: DeviceStatus, val reasons: List<String>)

    fun calculate(input: Input): Output {
        var score = 0
        val reasons = mutableListOf<String>()

        // Unknown / unnamed device
        if (input.name.isNullOrBlank()) {
            score += 20
            reasons += "Unnamed / unknown BLE device"
        }

        // Known device categories (earbuds, watches, trackers advertised with recognizable
        // names) are treated as lower risk.
        if (input.isKnownDeviceType) {
            score -= 15
            reasons += "Recognized as a common accessory type"
        }

        // Strong, sustained signal suggests something physically close and stationary,
        // which is one (not conclusive) indicator worth reviewing.
        if (input.rssi >= -50) {
            score += 15
            reasons += "Strong signal (RSSI ${input.rssi} dBm)"
        } else if (input.rssi >= -65) {
            score += 5
            reasons += "Moderate signal (RSSI ${input.rssi} dBm)"
        }

        // Persistence: device keeps being seen across scan cycles instead of passing by.
        if (input.presenceDurationSeconds >= 180) {
            score += 18
            reasons += "Persistent presence (${input.presenceDurationSeconds / 60} min)"
        } else if (input.presenceDurationSeconds >= 60) {
            score += 8
            reasons += "Present for over a minute"
        }

        // Repeated detection across distinct advertisement bursts.
        if (input.detectionCount >= 5) {
            score += 12
            reasons += "Repeated detection (${input.detectionCount} times)"
        } else if (input.detectionCount >= 3) {
            score += 6
            reasons += "Detected multiple times"
        }

        if (!input.hasManufacturerInfo) {
            score += 5
            reasons += "No manufacturer information advertised"
        }

        val clamped = score.coerceIn(0, 100)
        val status = when {
            clamped >= 65 -> DeviceStatus.SUSPICIOUS
            clamped >= 35 -> DeviceStatus.REVIEW
            else -> DeviceStatus.NORMAL
        }
        return Output(clamped, status, reasons)
    }

    /** Heuristic name match against common consumer accessory categories. */
    fun looksLikeKnownAccessory(name: String?): Boolean {
        if (name.isNullOrBlank()) return false
        val n = name.lowercase()
        val knownTokens = listOf(
            "buds", "earbuds", "headphone", "headset", "watch", "band",
            "airpods", "speaker", "mouse", "keyboard", "tv", "car", "pen", "tag"
        )
        return knownTokens.any { n.contains(it) }
    }
}
