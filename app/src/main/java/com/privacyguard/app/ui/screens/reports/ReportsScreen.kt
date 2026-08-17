package com.privacyguard.app.ui.screens.reports

import android.content.Intent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.background
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import com.privacyguard.app.ui.components.SectionCard
import com.privacyguard.app.ui.theme.*
import java.io.File
import java.text.SimpleDateFormat
import java.util.*

@Composable
fun ReportsScreen(viewModel: ReportsViewModel, onBack: () -> Unit) {
    val reports by viewModel.reports.collectAsState()
    val context = LocalContext.current
    val df = remember { SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.getDefault()) }

    Column(modifier = Modifier.fillMaxSize().background(BackgroundDark).padding(20.dp)) {
        Text("INCIDENT REPORTS", style = MaterialTheme.typography.headlineMedium, color = TextPrimary)
        Spacer(Modifier.height(16.dp))

        if (reports.isEmpty()) {
            Text("No incident reports saved yet. Save a report from a scan's results screen.", color = TextSecondary)
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                items(reports) { report ->
                    SectionCard {
                        Text(report.incidentCode, color = TextPrimary, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.height(4.dp))
                        Text(df.format(Date(report.createdAtMillis)), color = TextSecondary, fontSize = 13.sp)
                        if (report.userNotes.isNotBlank()) {
                            Spacer(Modifier.height(6.dp))
                            Text(report.userNotes, color = TextSecondary, fontSize = 13.sp)
                        }
                        Spacer(Modifier.height(10.dp))
                        if (report.pdfFilePath != null) {
                            OutlinedButton(onClick = {
                                val file = File(report.pdfFilePath)
                                if (file.exists()) {
                                    val uri = FileProvider.getUriForFile(context, "com.privacyguard.app.fileprovider", file)
                                    val intent = Intent(Intent.ACTION_SEND).apply {
                                        type = "application/pdf"
                                        putExtra(Intent.EXTRA_STREAM, uri)
                                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                    }
                                    context.startActivity(Intent.createChooser(intent, "Share Incident Report"))
                                }
                            }) { Text("Share PDF") }
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(16.dp))
        TextButton(onClick = onBack) { Text("Back") }
    }
}
