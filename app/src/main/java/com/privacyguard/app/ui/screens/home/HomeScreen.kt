package com.privacyguard.app.ui.screens.home

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.background
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.privacyguard.app.ui.components.RiskBadge
import com.privacyguard.app.ui.components.SectionCard
import com.privacyguard.app.ui.components.StatusRow
import com.privacyguard.app.ui.components.DemoModeBadge
import com.privacyguard.app.ui.theme.*
import java.text.SimpleDateFormat
import java.util.*

@Composable
fun HomeScreen(
    viewModel: HomeViewModel,
    onStartScan: () -> Unit,
    onOpenHistory: () -> Unit,
    onOpenReports: () -> Unit,
    onOpenGuidedSafety: () -> Unit,
    onOpenPrivacyShield: () -> Unit,
    onOpenSettings: () -> Unit
) {
    val session by viewModel.latestSession.collectAsState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(BackgroundDark)
            .verticalScroll(rememberScrollState())
            .padding(20.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text("PRIVACYGUARD", style = MaterialTheme.typography.headlineMedium, color = TextPrimary)
                Text("Surveillance Detection & Privacy Protection", color = TextSecondary, fontSize = 12.sp)
            }
            IconButton(onClick = onOpenSettings) {
                Icon(Icons.Default.Settings, contentDescription = "Settings", tint = TextSecondary)
            }
        }

        Spacer(Modifier.height(20.dp))

        SectionCard {
            Text("Protection Status", color = TextSecondary, fontSize = 13.sp)
            Spacer(Modifier.height(8.dp))
            if (session == null) {
                RiskBadge("LOW")
                Spacer(Modifier.height(4.dp))
                Text("No scans yet — run your first security scan.", color = TextSecondary, fontSize = 13.sp)
            } else {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    RiskBadge(session!!.riskLevel)
                    if (session!!.isDemoMode) {
                        Spacer(Modifier.width(8.dp))
                        DemoModeBadge()
                    }
                }
            }
            Spacer(Modifier.height(16.dp))
            val df = remember { SimpleDateFormat("dd MMM, hh:mm a", Locale.getDefault()) }
            StatusRow("Last Scan", session?.let { df.format(Date(it.timestampMillis)) } ?: "Never")
            StatusRow("Risk Score", session?.let { "${it.overallRiskScore} / 100" } ?: "-")
            StatusRow("Bluetooth", session?.let { "Score ${it.bluetoothScore}/100" } ?: "Not scanned")
            StatusRow("Wi-Fi Analysis", session?.let { "Score ${it.wifiScore}/100" } ?: "Not scanned")
            StatusRow("Optical Scan", session?.let { "Score ${it.opticalScore}/100" } ?: "Not scanned")
            StatusRow("Suspicious Findings", session?.let { "${it.suspiciousDeviceCount}" } ?: "0")
        }

        Spacer(Modifier.height(20.dp))

        Button(
            onClick = onStartScan,
            modifier = Modifier.fillMaxWidth().height(56.dp),
            colors = ButtonDefaults.buttonColors(containerColor = AccentCyan, contentColor = BackgroundDark)
        ) {
            Icon(Icons.Default.Shield, contentDescription = null)
            Spacer(Modifier.width(8.dp))
            Text("START SECURITY SCAN", fontWeight = FontWeight.Bold)
        }

        Spacer(Modifier.height(20.dp))

        Text("QUICK ACCESS", color = TextSecondary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.height(10.dp))

        val quickActions = listOf(
            Triple("Scan History", Icons.Default.History, onOpenHistory),
            Triple("Incident Reports", Icons.Default.Description, onOpenReports),
            Triple("Guided Safety", Icons.Default.Support, onOpenGuidedSafety),
            Triple("Privacy Shield", Icons.Default.Security, onOpenPrivacyShield)
        )

        quickActions.chunked(2).forEach { row ->
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                row.forEach { (label, icon, action) ->
                    OutlinedButton(
                        onClick = action,
                        modifier = Modifier.weight(1f).height(64.dp)
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(icon, contentDescription = null, tint = AccentCyan)
                            Spacer(Modifier.height(4.dp))
                            Text(label, fontSize = 11.sp)
                        }
                    }
                }
            }
            Spacer(Modifier.height(12.dp))
        }
    }
}
