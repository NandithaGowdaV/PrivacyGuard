package com.privacyguard.app.data.database.dao

import androidx.room.*
import com.privacyguard.app.data.database.entities.*
import kotlinx.coroutines.flow.Flow

@Dao
interface ScanDao {

    @Insert
    suspend fun insertSession(session: ScanSessionEntity): Long

    @Insert
    suspend fun insertBluetoothDevices(devices: List<BluetoothDeviceEntity>)

    @Insert
    suspend fun insertWifiObservations(observations: List<WifiObservationEntity>)

    @Insert
    suspend fun insertOpticalFindings(findings: List<OpticalFindingEntity>)

    @Insert
    suspend fun insertIncidentReport(report: IncidentReportEntity): Long

    @Query("SELECT * FROM scan_sessions ORDER BY timestampMillis DESC")
    fun observeAllSessions(): Flow<List<ScanSessionEntity>>

    @Query("SELECT * FROM scan_sessions ORDER BY timestampMillis DESC LIMIT 1")
    fun observeLatestSession(): Flow<ScanSessionEntity?>

    @Query("SELECT * FROM scan_sessions WHERE id = :sessionId")
    suspend fun getSession(sessionId: Long): ScanSessionEntity?

    @Query("SELECT * FROM bluetooth_devices WHERE scanSessionId = :sessionId")
    suspend fun getBluetoothDevices(sessionId: Long): List<BluetoothDeviceEntity>

    @Query("SELECT * FROM wifi_observations WHERE scanSessionId = :sessionId")
    suspend fun getWifiObservations(sessionId: Long): List<WifiObservationEntity>

    @Query("SELECT * FROM optical_findings WHERE scanSessionId = :sessionId")
    suspend fun getOpticalFindings(sessionId: Long): List<OpticalFindingEntity>

    @Query("SELECT * FROM incident_reports WHERE scanSessionId = :sessionId")
    suspend fun getIncidentReport(sessionId: Long): IncidentReportEntity?

    @Query("SELECT * FROM incident_reports ORDER BY createdAtMillis DESC")
    fun observeAllReports(): Flow<List<IncidentReportEntity>>

    @Query("DELETE FROM scan_sessions")
    suspend fun clearSessions()

    @Query("DELETE FROM bluetooth_devices")
    suspend fun clearBluetoothDevices()

    @Query("DELETE FROM wifi_observations")
    suspend fun clearWifiObservations()

    @Query("DELETE FROM optical_findings")
    suspend fun clearOpticalFindings()

    @Query("DELETE FROM incident_reports")
    suspend fun clearIncidentReports()

    @Transaction
    suspend fun clearAllHistory() {
        clearIncidentReports()
        clearOpticalFindings()
        clearWifiObservations()
        clearBluetoothDevices()
        clearSessions()
    }
}
