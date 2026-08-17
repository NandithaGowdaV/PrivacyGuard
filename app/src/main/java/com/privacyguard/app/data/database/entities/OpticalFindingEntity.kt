package com.privacyguard.app.data.database.entities

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "optical_findings")
data class OpticalFindingEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val scanSessionId: Long,
    val confidence: Int, // 0-100
    val regionDescription: String, // e.g. "Upper-right area of frame"
    val possibleExplanation: String,
    val evidenceImagePath: String?,
    val boxLeft: Float,
    val boxTop: Float,
    val boxRight: Float,
    val boxBottom: Float,
    val isDemoFinding: Boolean
)
