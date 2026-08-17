package com.privacyguard.app.reports

import com.privacyguard.app.data.repository.SessionDetail
import java.text.SimpleDateFormat
import java.util.*

/**
 * Builds the plain-text/structured content of an incident report from a persisted
 * scan session. [PdfExporter] turns this into an actual PDF file on disk.
 */
object ReportGenerator {

    fun generateIncidentCode(sessionId: Long, timestampMillis: Long): String {
        val year = Calendar.getInstance().apply { timeInMillis = timestampMillis }.get(Calendar.YEAR)
        return "PG-$year-${sessionId.toString().padStart(3, '0')}"
    }

    data class ReportContent(
        val incidentCode: String,
        val dateLabel: String,
        val timeLabel: String,
        val locationLabel: String,
        val riskLevel: String,
        val riskScore: Int,
        val bluetoothSummary: String,
        val wifiSummary: String,
        val opticalSummary: String,
        val recommendation: String,
        val factors: List<String>
    )

    fun build(detail: SessionDetail, userNotes: String): ReportContent {
        val dateFormat = SimpleDateFormat("dd MMMM yyyy", Locale.getDefault())
        val timeFormat = SimpleDateFormat("hh:mm a", Locale.getDefault())
        val date = Date(detail.session.timestampMillis)

        val suspiciousBle = detail.bluetoothDevices.count { it.status == "SUSPICIOUS" }
        val unusualWifi = detail.wifiObservations.count { it.isUnusual }
        val opticalCandidates = detail.opticalFindings.size

        val recommendation = when (detail.session.riskLevel) {
            "HIGH" -> "Inspect the highlighted areas and follow the guided safety steps. Consider contacting property management or the appropriate authority."
            "SUSPICIOUS" -> "Review the flagged devices/networks and re-scan the area. Follow guided safety steps if anything remains unclear."
            else -> "No significant indicators were found. Continue normal use; re-scan if circumstances change."
        }

        return ReportContent(
            incidentCode = generateIncidentCode(detail.session.id, detail.session.timestampMillis),
            dateLabel = dateFormat.format(date),
            timeLabel = timeFormat.format(date),
            locationLabel = detail.session.locationLabel ?: "Not provided",
            riskLevel = detail.session.riskLevel,
            riskScore = detail.session.overallRiskScore,
            bluetoothSummary = "$suspiciousBle suspicious device(s) out of ${detail.bluetoothDevices.size} observed",
            wifiSummary = "$unusualWifi unusual network observation(s) out of ${detail.wifiObservations.size} observed",
            opticalSummary = "$opticalCandidates possible reflection candidate(s)",
            recommendation = recommendation,
            factors = detail.factors.map { "+${it.points} ${it.description}" }
        )
    }
}
