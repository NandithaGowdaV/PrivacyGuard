package com.privacyguard.app.reports

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.pdf.PdfDocument
import java.io.File
import java.io.FileOutputStream

/**
 * Renders a [ReportGenerator.ReportContent] to an actual PDF file using Android's
 * built-in android.graphics.pdf.PdfDocument API — no third-party PDF library required,
 * which keeps the project buildable without extra native/AAR dependencies.
 */
object PdfExporter {

    private const val PAGE_WIDTH = 595 // A4 at 72dpi
    private const val PAGE_HEIGHT = 842
    private const val MARGIN = 48f

    fun export(context: Context, content: ReportGenerator.ReportContent): File {
        val document = PdfDocument()
        val pageInfo = PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, 1).create()
        val page = document.startPage(pageInfo)
        val canvas: Canvas = page.canvas

        val titlePaint = Paint().apply { color = Color.BLACK; textSize = 18f; isFakeBoldText = true }
        val headerPaint = Paint().apply { color = Color.rgb(30, 30, 30); textSize = 13f; isFakeBoldText = true }
        val bodyPaint = Paint().apply { color = Color.DKGRAY; textSize = 11f }
        val riskPaint = Paint().apply {
            textSize = 14f
            isFakeBoldText = true
            color = when (content.riskLevel) {
                "HIGH" -> Color.rgb(220, 38, 38)
                "SUSPICIOUS" -> Color.rgb(217, 119, 6)
                else -> Color.rgb(22, 163, 74)
            }
        }

        var y = MARGIN

        canvas.drawText("PRIVACY INCIDENT REPORT", MARGIN, y, titlePaint); y += 28f
        canvas.drawLine(MARGIN, y, PAGE_WIDTH - MARGIN, y, bodyPaint); y += 20f

        y = drawLabelValue(canvas, "Incident ID", content.incidentCode, MARGIN, y, headerPaint, bodyPaint)
        y = drawLabelValue(canvas, "Date", content.dateLabel, MARGIN, y, headerPaint, bodyPaint)
        y = drawLabelValue(canvas, "Time", content.timeLabel, MARGIN, y, headerPaint, bodyPaint)
        y = drawLabelValue(canvas, "Location", content.locationLabel, MARGIN, y, headerPaint, bodyPaint)
        y += 8f

        canvas.drawText("Overall Risk: ${content.riskLevel}", MARGIN, y, riskPaint); y += 18f
        canvas.drawText("Risk Score: ${content.riskScore} / 100", MARGIN, y, bodyPaint); y += 26f

        y = drawSection(canvas, "BLUETOOTH", content.bluetoothSummary, MARGIN, y, headerPaint, bodyPaint)
        y = drawSection(canvas, "WI-FI", content.wifiSummary, MARGIN, y, headerPaint, bodyPaint)
        y = drawSection(canvas, "OPTICAL", content.opticalSummary, MARGIN, y, headerPaint, bodyPaint)

        y += 6f
        canvas.drawText("WHY THIS RESULT?", MARGIN, y, headerPaint); y += 18f
        content.factors.take(8).forEach { factor ->
            canvas.drawText("• $factor", MARGIN + 4f, y, bodyPaint)
            y += 15f
        }
        y += 10f

        canvas.drawText("RECOMMENDATION", MARGIN, y, headerPaint); y += 18f
        y = drawWrapped(canvas, content.recommendation, MARGIN, y, bodyPaint)
        y += 18f

        val disclaimer = "This report is generated from smartphone-accessible signals and visual analysis. " +
            "Findings are indicators and should not be treated as definitive proof of surveillance."
        val disclaimerPaint = Paint(bodyPaint).apply { textSize = 9f; color = Color.GRAY }
        drawWrapped(canvas, disclaimer, MARGIN, PAGE_HEIGHT - MARGIN - 20f, disclaimerPaint)

        document.finishPage(page)

        val reportsDir = File(context.filesDir, "reports").apply { mkdirs() }
        val file = File(reportsDir, "${content.incidentCode}.pdf")
        FileOutputStream(file).use { document.writeTo(it) }
        document.close()
        return file
    }

    private fun drawLabelValue(canvas: Canvas, label: String, value: String, x: Float, y: Float, headerPaint: Paint, bodyPaint: Paint): Float {
        canvas.drawText("$label:", x, y, headerPaint)
        canvas.drawText(value, x + 110f, y, bodyPaint)
        return y + 17f
    }

    private fun drawSection(canvas: Canvas, title: String, summary: String, x: Float, y: Float, headerPaint: Paint, bodyPaint: Paint): Float {
        canvas.drawText(title, x, y, headerPaint)
        canvas.drawText(summary, x, y + 15f, bodyPaint)
        return y + 32f
    }

    private fun drawWrapped(canvas: Canvas, text: String, x: Float, y: Float, paint: Paint): Float {
        val maxWidth = PAGE_WIDTH - 2 * MARGIN
        val words = text.split(" ")
        var line = StringBuilder()
        var currentY = y
        for (word in words) {
            val testLine = if (line.isEmpty()) word else "$line $word"
            if (paint.measureText(testLine) > maxWidth) {
                canvas.drawText(line.toString(), x, currentY, paint)
                currentY += paint.textSize + 4f
                line = StringBuilder(word)
            } else {
                line = StringBuilder(testLine)
            }
        }
        if (line.isNotEmpty()) {
            canvas.drawText(line.toString(), x, currentY, paint)
            currentY += paint.textSize + 4f
        }
        return currentY
    }
}
