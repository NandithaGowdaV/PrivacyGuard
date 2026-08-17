package com.privacyguard.app.reports

import com.privacyguard.app.data.database.entities.BluetoothDeviceEntity
import com.privacyguard.app.data.database.entities.ScanSessionEntity
import com.privacyguard.app.data.database.entities.WifiObservationEntity
import com.privacyguard.app.data.repository.SessionDetail
import com.privacyguard.app.detection.RiskFactor
import org.junit.Assert.*
import org.junit.Test

class ReportGeneratorTest {

    private fun sampleDetail(riskLevel: String, score: Int): SessionDetail {
        val session = ScanSessionEntity(
            id = 1,
            timestampMillis = System.currentTimeMillis(),
            isDemoMode = false,
            locationLabel = "Test City",
            bluetoothScore = 40,
            wifiScore = 20,
            opticalScore = 30,
            persistenceScore = 10,
            overallRiskScore = score,
            riskLevel = riskLevel,
            suspiciousDeviceCount = 2,
            scoreExplanationJson = "[]"
        )
        val bleDevices = listOf(
            BluetoothDeviceEntity(
                scanSessionId = 1, address = "AA:BB", name = null, rssi = -40,
                manufacturerInfo = null, firstSeenMillis = 0, lastSeenMillis = 1000,
                detectionCount = 3, presenceDurationSeconds = 200, isKnownDeviceType = false,
                suspicionScore = 78, status = "SUSPICIOUS", isDemoDevice = false
            )
        )
        val wifiObservations = listOf(
            WifiObservationEntity(
                scanSessionId = 1, ssid = "Unknown_5G", bssid = "AA:BB:CC", signalDbm = -40,
                frequencyMHz = 5200, securityType = "Open", isCurrentNetwork = false,
                isUnusual = true, reasonFlags = "open_security", isDemoNetwork = false
            )
        )
        return SessionDetail(
            session = session,
            bluetoothDevices = bleDevices,
            wifiObservations = wifiObservations,
            opticalFindings = emptyList(),
            factors = listOf(RiskFactor(20, "Suspicious BLE device"))
        )
    }

    @Test
    fun `incident code follows PG-year-id format`() {
        val code = ReportGenerator.generateIncidentCode(sessionId = 7, timestampMillis = System.currentTimeMillis())
        assertTrue(code.matches(Regex("PG-\\d{4}-\\d{3}")))
        assertTrue(code.endsWith("007"))
    }

    @Test
    fun `high risk recommendation mentions authorities`() {
        val content = ReportGenerator.build(sampleDetail("HIGH", 72), "")
        assertTrue(content.recommendation.contains("authority", ignoreCase = true))
        assertEquals("HIGH", content.riskLevel)
        assertEquals(72, content.riskScore)
    }

    @Test
    fun `low risk recommendation does not alarm the user`() {
        val content = ReportGenerator.build(sampleDetail("LOW", 12), "")
        assertFalse(content.recommendation.contains("authority", ignoreCase = true))
    }

    @Test
    fun `summaries reflect counted findings`() {
        val content = ReportGenerator.build(sampleDetail("SUSPICIOUS", 45), "")
        assertTrue(content.bluetoothSummary.contains("1 suspicious"))
        assertTrue(content.wifiSummary.contains("1 unusual"))
    }
}
