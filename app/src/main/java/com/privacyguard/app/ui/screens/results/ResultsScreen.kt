package com.privacyguard.app.ui.screens.results

import android.content.Intent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.background
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import com.privacyguard.app.ui.components.*
import com.privacyguard.app.ui.theme.*
import java.io.File

@Composable
fun ResultsScreen(
    sessionId: Long,
    viewModel: ResultsViewModel,
    onViewBluetoothDetails: (Long) -> Unit,
    onViewWifiDetails: (Long) -> Unit,
    onOpenGuidedSafety: () -> Unit,
    onBackToHome: () -> Unit
) {
    val detail by viewModel.detail.collectAsState()
    val savedPdfPath by viewModel.savedPdfPath.collectAsState()
    val context = LocalContext.current
    var notes by remember { mutableStateOf("") }

    LaunchedEffect(sessionId) { viewModel.load(sessionId) }

    val d = detail
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(BackgroundDark)
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        if (d == null) {
            Spacer(Modifier.height(80.dp))
            CircularProgressIndicator(color = AccentCyan)
            return@Column
        }

        Text("SECURITY SCAN COMPLETE", color = TextSecondary, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.height(16.dp))
        if (d.session.isDemoMode) {
            DemoModeBadge()
            Spacer(Modifier.height(10.dp))
        }
        RiskBadge(d.session.riskLevel)
        Spacer(Modifier.height(16.dp))
        ScoreGauge(d.session.overallRiskScore, d.session.riskLevel)

        Spacer(Modifier.height(24.dp))

        SectionCard(title = "Findings Summary") {
            StatusRow("Bluetooth", "${d.bluetoothDevices.count { it.status == "SUSPICIOUS" }} suspicious observation(s)")
            StatusRow("Wi-Fi", "${d.wifiObservations.count { it.isUnusual }} unusual observation(s)")
            StatusRow("Optical", "${d.opticalFindings.size} possible reflection candidate(s)")
        }

        Spacer(Modifier.height(16.dp))

        SectionCard(title = "Why This Result?") {
            if (d.factors.isEmpty()) {
                Text("No significant risk factors were found.", color = TextSecondary, fontSize = 13.sp)
            } else {
                d.factors.take(10).forEach { factor ->
                    Text("• +${factor.points}  ${factor.description}", color = TextSecondary, fontSize = 13.sp, modifier = Modifier.padding(vertical = 3.dp))
                }
            }
        }

        Spacer(Modifier.height(16.dp))

        SectionCard(title = "Recommended Action") {
            Text(
                when (d.session.riskLevel) {
                    "HIGH" -> "Review the highlighted areas and follow the guided safety steps."
                    "SUSPICIOUS" -> "Review the flagged devices/networks and consider a follow-up scan."
                    else -> "No significant indicators were found. Continue normal use."
                },
                color = TextPrimary, fontSize = 14.sp
            )
        }

        Spacer(Modifier.height(20.dp))

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            OutlinedButton(onClick = { onViewBluetoothDetails(sessionId) }, modifier = Modifier.weight(1f)) {
                Text("Bluetooth", fontSize = 12.sp)
            }
            OutlinedButton(onClick = { onViewWifiDetails(sessionId) }, modifier = Modifier.weight(1f)) {
                Text("Wi-Fi", fontSize = 12.sp)
            }
        }

        Spacer(Modifier.height(12.dp))

        if (d.session.riskLevel != "LOW") {
            Button(
                onClick = onOpenGuidedSafety,
                modifier = Modifier.fillMaxWidth().height(50.dp),
                colors = ButtonDefaults.buttonColors(containerColor = riskColor(d.session.riskLevel))
            ) {
                Text("GUIDED SAFETY", fontWeight = FontWeight.Bold)
            }
            Spacer(Modifier.height(12.dp))
        }

        OutlinedTextField(
            value = notes,
            onValueChange = { notes = it },
            label = { Text("Notes for incident report (optional)") },
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(12.dp))

        Button(
            onClick = { viewModel.saveReport(notes) },
            modifier = Modifier.fillMaxWidth().height(50.dp)
        ) {
            Text("SAVE REPORT (PDF)")
        }

        if (savedPdfPath != null) {
            Spacer(Modifier.height(10.dp))
            OutlinedButton(
                onClick = {
                    val file = File(savedPdfPath!!)
                    val uri = FileProvider.getUriForFile(context, "com.privacyguard.app.fileprovider", file)
                    val intent = Intent(Intent.ACTION_SEND).apply {
                        type = "application/pdf"
                        putExtra(Intent.EXTRA_STREAM, uri)
                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    }
                    context.startActivity(Intent.createChooser(intent, "Share Incident Report"))
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("SHARE REPORT")
            }
        }

        Spacer(Modifier.height(16.dp))
        TextButton(onClick = onBackToHome) { Text("Back to Home") }
        Spacer(Modifier.height(20.dp))
    }
}
