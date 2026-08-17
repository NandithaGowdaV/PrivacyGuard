package com.privacyguard.app.ui.screens.wifi

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.background
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.privacyguard.app.ui.components.SectionCard
import com.privacyguard.app.ui.components.riskColor
import com.privacyguard.app.ui.screens.results.ResultsViewModel
import com.privacyguard.app.ui.theme.*

@Composable
fun WifiScreen(sessionId: Long, onBack: () -> Unit) {
    val viewModel: ResultsViewModel = viewModel()
    val detail by viewModel.detail.collectAsState()
    LaunchedEffect(sessionId) { viewModel.load(sessionId) }

    Column(modifier = Modifier.fillMaxSize().background(BackgroundDark).padding(20.dp)) {
        Text("WIRELESS ENVIRONMENT", style = MaterialTheme.typography.headlineMedium, color = TextPrimary)
        Spacer(Modifier.height(16.dp))

        val networks = detail?.wifiObservations.orEmpty()
        if (networks.isEmpty()) {
            Text("No Wi-Fi networks were recorded for this scan.", color = TextSecondary)
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                items(networks) { net ->
                    SectionCard {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(net.ssid ?: "Hidden network", color = TextPrimary, fontWeight = FontWeight.SemiBold)
                            if (net.isCurrentNetwork) {
                                Text("CONNECTED", color = riskColor("LOW"), fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            } else if (net.isUnusual) {
                                Text("REVIEW", color = riskColor("SUSPICIOUS"), fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                        Spacer(Modifier.height(8.dp))
                        Text("BSSID: ${net.bssid ?: "Not available"}", color = TextSecondary, fontSize = 13.sp)
                        Text("Signal: ${net.signalDbm} dBm", color = TextSecondary, fontSize = 13.sp)
                        Text("Security: ${net.securityType ?: "Unknown"}", color = TextSecondary, fontSize = 13.sp)
                        net.frequencyMHz?.let { Text("Frequency: $it MHz", color = TextSecondary, fontSize = 13.sp) }
                        if (net.reasonFlags.isNotBlank()) {
                            Spacer(Modifier.height(6.dp))
                            Text("Flags: ${net.reasonFlags.replace(",", ", ")}", color = TextPrimary, fontSize = 12.sp)
                        }
                        if (net.isDemoNetwork) {
                            Spacer(Modifier.height(4.dp))
                            Text("DEMO DATA", color = AccentCyan, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(16.dp))
        TextButton(onClick = onBack) { Text("Back") }
    }
}
