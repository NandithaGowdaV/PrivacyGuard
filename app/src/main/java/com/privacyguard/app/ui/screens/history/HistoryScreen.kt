package com.privacyguard.app.ui.screens.history

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.background
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.privacyguard.app.ui.components.DemoModeBadge
import com.privacyguard.app.ui.components.RiskBadge
import com.privacyguard.app.ui.components.SectionCard
import com.privacyguard.app.ui.theme.*
import java.text.SimpleDateFormat
import java.util.*

@Composable
fun HistoryScreen(
    viewModel: HistoryViewModel,
    onOpenSession: (Long) -> Unit,
    onBack: () -> Unit
) {
    val history by viewModel.history.collectAsState()
    var showClearConfirm by remember { mutableStateOf(false) }
    val df = remember { SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.getDefault()) }

    Column(modifier = Modifier.fillMaxSize().background(BackgroundDark).padding(20.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("SCAN HISTORY", style = MaterialTheme.typography.headlineMedium, color = TextPrimary)
            if (history.isNotEmpty()) {
                TextButton(onClick = { showClearConfirm = true }) { Text("Clear") }
            }
        }
        Spacer(Modifier.height(16.dp))

        if (history.isEmpty()) {
            Text("No scans recorded yet. Run a security scan to build history.", color = TextSecondary)
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                items(history) { session ->
                    SectionCard(modifier = Modifier.clickable { onOpenSession(session.id) }) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Column {
                                Text(df.format(Date(session.timestampMillis)), color = TextPrimary, fontWeight = FontWeight.Medium)
                                Spacer(Modifier.height(6.dp))
                                Row {
                                    RiskBadge(session.riskLevel)
                                    if (session.isDemoMode) {
                                        Spacer(Modifier.width(8.dp))
                                        DemoModeBadge()
                                    }
                                }
                            }
                            Text("${session.overallRiskScore}/100", color = TextPrimary, fontWeight = FontWeight.Bold, fontSize = 18.sp)
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(16.dp))
        TextButton(onClick = onBack) { Text("Back") }
    }

    if (showClearConfirm) {
        AlertDialog(
            onDismissRequest = { showClearConfirm = false },
            title = { Text("Clear scan history?") },
            text = { Text("This permanently deletes all scan sessions, findings, and incident reports stored on this device.") },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.clearHistory()
                    showClearConfirm = false
                }) { Text("Clear", color = RiskHigh) }
            },
            dismissButton = {
                TextButton(onClick = { showClearConfirm = false }) { Text("Cancel") }
            }
        )
    }
}
