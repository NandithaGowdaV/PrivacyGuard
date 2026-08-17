package com.privacyguard.app.data.database.entities

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * A single completed (or in-progress) security scan session.
 * This is the parent record that Bluetooth, Wi-Fi and Optical findings link back to.
 */
@Entity(tableName = "scan_sessions")
data class ScanSessionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val timestampMillis: Long,
    val isDemoMode: Boolean,
    val locationLabel: String?,
    val bluetoothScore: Int,
    val wifiScore: Int,
    val opticalScore: Int,
    val persistenceScore: Int,
    val overallRiskScore: Int,
    val riskLevel: String, // LOW, SUSPICIOUS, HIGH
    val suspiciousDeviceCount: Int,
    val scoreExplanationJson: String // serialized list of contributing factors
)
