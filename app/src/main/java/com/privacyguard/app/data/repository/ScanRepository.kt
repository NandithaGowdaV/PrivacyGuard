package com.privacyguard.app.data.repository

import android.content.Context
import com.privacyguard.app.data.database.AppDatabase
import com.privacyguard.app.data.database.entities.*
import com.privacyguard.app.detection.*
import com.privacyguard.app.threat.ThreatEngine
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject

/**
 * Single source of truth that persists the outcome of a completed scan (real or demo)
 * and exposes history/reports as Flows backed by Room, so the UI updates automatically.
 */
class ScanRepository(context: Context) {

    private val dao = AppDatabase.getInstance(context).scanDao()

    fun observeHistory(): Flow<List<ScanSessionEntity>> = dao.observeAllSessions()

    fun observeLatestSession(): Flow<ScanSessionEntity?> = dao.observeLatestSession()

    fun observeReports(): Flow<List<IncidentReportEntity>> = dao.observeAllReports()

    suspend fun saveScan(
        isDemoMode: Boolean,
        locationLabel: String?,
        bleDevices: List<BleDeviceResult>,
        wifiObservations: List<WifiObservationResult>,
        opticalFindings: List<OpticalFindingResult>
    ): Long {
        val assessment = ThreatEngine.assess(bleDevices, wifiObservations, opticalFindings)

        val explanationJson = JSONArray().apply {
            assessment.factors.forEach { factor ->
                put(JSONObject().apply {
                    put("points", factor.points)
                    put("description", factor.description)
                })
            }
        }.toString()

        val session = ScanSessionEntity(
            timestampMillis = System.currentTimeMillis(),
            isDemoMode = isDemoMode,
            locationLabel = locationLabel,
            bluetoothScore = assessment.bluetoothScore,
            wifiScore = assessment.wifiScore,
            opticalScore = assessment.opticalScore,
            persistenceScore = assessment.persistenceScore,
            overallRiskScore = assessment.overallScore,
            riskLevel = assessment.riskLevel.name,
            suspiciousDeviceCount = assessment.suspiciousDeviceCount,
            scoreExplanationJson = explanationJson
        )
        val sessionId = dao.insertSession(session)

        dao.insertBluetoothDevices(bleDevices.map {
            BluetoothDeviceEntity(
                scanSessionId = sessionId,
                address = it.address,
                name = it.name,
                rssi = it.rssi,
                manufacturerInfo = it.manufacturerInfo,
                firstSeenMillis = it.firstSeenMillis,
                lastSeenMillis = it.lastSeenMillis,
                detectionCount = it.detectionCount,
                presenceDurationSeconds = it.presenceDurationSeconds,
                isKnownDeviceType = it.isKnownDeviceType,
                suspicionScore = it.suspicionScore,
                status = it.status.name,
                isDemoDevice = it.isDemoDevice
            )
        })

        dao.insertWifiObservations(wifiObservations.map {
            WifiObservationEntity(
                scanSessionId = sessionId,
                ssid = it.ssid,
                bssid = it.bssid,
                signalDbm = it.signalDbm,
                frequencyMHz = it.frequencyMHz,
                securityType = it.securityType,
                isCurrentNetwork = it.isCurrentNetwork,
                isUnusual = it.isUnusual,
                reasonFlags = it.reasonFlags.joinToString(","),
                isDemoNetwork = it.isDemoNetwork
            )
        })

        dao.insertOpticalFindings(opticalFindings.map {
            OpticalFindingEntity(
                scanSessionId = sessionId,
                confidence = it.confidence,
                regionDescription = it.regionDescription,
                possibleExplanation = it.possibleExplanation,
                evidenceImagePath = it.evidenceImagePath,
                boxLeft = it.boxLeft, boxTop = it.boxTop, boxRight = it.boxRight, boxBottom = it.boxBottom,
                isDemoFinding = it.isDemoFinding
            )
        })

        return sessionId
    }

    suspend fun getSessionDetail(sessionId: Long): SessionDetail? {
        val session = dao.getSession(sessionId) ?: return null
        return SessionDetail(
            session = session,
            bluetoothDevices = dao.getBluetoothDevices(sessionId),
            wifiObservations = dao.getWifiObservations(sessionId),
            opticalFindings = dao.getOpticalFindings(sessionId),
            factors = parseFactors(session.scoreExplanationJson)
        )
    }

    suspend fun saveIncidentReport(sessionId: Long, incidentCode: String, notes: String, pdfPath: String?): Long {
        return dao.insertIncidentReport(
            IncidentReportEntity(
                scanSessionId = sessionId,
                incidentCode = incidentCode,
                createdAtMillis = System.currentTimeMillis(),
                userNotes = notes,
                pdfFilePath = pdfPath
            )
        )
    }

    suspend fun getIncidentReport(sessionId: Long) = dao.getIncidentReport(sessionId)

    suspend fun clearAllHistory() = dao.clearAllHistory()

    private fun parseFactors(json: String): List<RiskFactor> {
        return try {
            val array = JSONArray(json)
            (0 until array.length()).map { i ->
                val obj = array.getJSONObject(i)
                RiskFactor(obj.getInt("points"), obj.getString("description"))
            }
        } catch (_: Exception) {
            emptyList()
        }
    }
}

data class SessionDetail(
    val session: ScanSessionEntity,
    val bluetoothDevices: List<BluetoothDeviceEntity>,
    val wifiObservations: List<WifiObservationEntity>,
    val opticalFindings: List<OpticalFindingEntity>,
    val factors: List<RiskFactor>
)
