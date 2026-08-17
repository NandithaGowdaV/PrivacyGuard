package com.privacyguard.app.data.database.entities

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "wifi_observations")
data class WifiObservationEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val scanSessionId: Long,
    val ssid: String?,
    val bssid: String?,
    val signalDbm: Int,
    val frequencyMHz: Int?,
    val securityType: String?,
    val isCurrentNetwork: Boolean,
    val isUnusual: Boolean,
    val reasonFlags: String, // comma-separated reasons e.g. "hidden_ssid,open_security"
    val isDemoNetwork: Boolean
)
