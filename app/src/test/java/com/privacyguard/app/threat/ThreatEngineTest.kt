package com.privacyguard.app.threat

import com.privacyguard.app.detection.*
import org.junit.Assert.*
import org.junit.Test

class ThreatEngineTest {

    private fun bleDevice(status: DeviceStatus, presenceSeconds: Long = 30, score: Int = 50) = BleDeviceResult(
        address = "AA:BB:CC:DD:EE:FF",
        name = null,
        rssi = -50,
        manufacturerInfo = null,
        firstSeenMillis = 0,
        lastSeenMillis = presenceSeconds * 1000,
        detectionCount = 3,
        presenceDurationSeconds = presenceSeconds,
        isKnownDeviceType = false,
        suspicionScore = score,
        status = status
    )

    @Test
    fun `no findings produces LOW risk with zero score`() {
        val result = ThreatEngine.assess(emptyList(), emptyList(), emptyList())
        assertEquals(0, result.overallScore)
        assertEquals(RiskLevel.LOW, result.riskLevel)
    }

    @Test
    fun `a single suspicious persistent BLE device raises risk above LOW`() {
        val devices = listOf(bleDevice(DeviceStatus.SUSPICIOUS, presenceSeconds = 200, score = 78))
        val result = ThreatEngine.assess(devices, emptyList(), emptyList())
        assertTrue(result.overallScore > 30)
        assertTrue(result.factors.isNotEmpty())
    }

    @Test
    fun `risk level classification boundaries are respected`() {
        assertEquals(RiskLevel.LOW, RiskLevel.fromScore(0))
        assertEquals(RiskLevel.LOW, RiskLevel.fromScore(30))
        assertEquals(RiskLevel.SUSPICIOUS, RiskLevel.fromScore(31))
        assertEquals(RiskLevel.SUSPICIOUS, RiskLevel.fromScore(60))
        assertEquals(RiskLevel.HIGH, RiskLevel.fromScore(61))
        assertEquals(RiskLevel.HIGH, RiskLevel.fromScore(100))
    }

    @Test
    fun `overall score never exceeds 100`() {
        val devices = (1..10).map { bleDevice(DeviceStatus.SUSPICIOUS, presenceSeconds = 400, score = 95) }
        val wifi = (1..10).map {
            WifiObservationResult(
                ssid = "Unknown_$it", bssid = "AA:BB:CC:00:00:0$it", signalDbm = -30,
                frequencyMHz = 2412, securityType = "Open", isCurrentNetwork = false,
                isUnusual = true, reasonFlags = listOf("open_security")
            )
        }
        val optical = (1..5).map {
            OpticalFindingResult(
                confidence = 95, regionDescription = "center", possibleExplanation = "lens",
                evidenceImagePath = null, boxLeft = 0f, boxTop = 0f, boxRight = 1f, boxBottom = 1f
            )
        }
        val result = ThreatEngine.assess(devices, wifi, optical)
        assertTrue(result.overallScore <= 100)
        assertEquals(RiskLevel.HIGH, result.riskLevel)
    }

    @Test
    fun `factors are sorted by descending points`() {
        val devices = listOf(
            bleDevice(DeviceStatus.SUSPICIOUS, presenceSeconds = 200, score = 78),
            bleDevice(DeviceStatus.REVIEW, presenceSeconds = 60, score = 40)
        )
        val result = ThreatEngine.assess(devices, emptyList(), emptyList())
        val points = result.factors.map { it.points }
        assertEquals(points.sortedDescending(), points)
    }
}
