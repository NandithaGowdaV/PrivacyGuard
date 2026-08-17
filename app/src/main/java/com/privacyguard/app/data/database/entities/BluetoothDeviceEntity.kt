package com.privacyguard.app.data.database.entities

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "bluetooth_devices")
data class BluetoothDeviceEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val scanSessionId: Long,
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
    val status: String, // NORMAL, REVIEW, SUSPICIOUS
    val isDemoDevice: Boolean
)
