package com.privacyguard.app.data.database.entities

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "incident_reports")
data class IncidentReportEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val scanSessionId: Long,
    val incidentCode: String, // e.g. PG-2026-001
    val createdAtMillis: Long,
    val userNotes: String,
    val pdfFilePath: String?
)
