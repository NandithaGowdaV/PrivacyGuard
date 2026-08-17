package com.privacyguard.app.ui.screens.bluetooth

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
import androidx.lifecycle.viewmodel.compose.viewModel
import com.privacyguard.app.ui.components.SectionCard
import com.privacyguard.app.ui.components.riskColor
import com.privacyguard.app.ui.screens.results.ResultsViewModel
import com.privacyguard.app.ui.theme.*

@Composable
fun BluetoothScreen(sessionId: Long, onBack: () -> Unit) {
    val viewModel: ResultsViewModel = viewModel()
    val detail by viewModel.detail.collectAsState()
    LaunchedEffect(sessionId) { viewModel.load(sessionId) }

    Column(modifier = Modifier.fillMaxSize().background(BackgroundDark).padding(20.dp)) {
        Text("BLUETOOTH / BLE DEVICES", style = MaterialTheme.typography.headlineMedium, color = TextPrimary)
        Spacer(Modifier.height(16.dp))

        val devices = detail?.bluetoothDevices.orEmpty()
        if (devices.isEmpty()) {
            Text("No BLE devices were recorded for this scan.", color = TextSecondary)
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                items(devices) { device ->
                    SectionCard {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(device.name ?: "Unknown BLE Device", color = TextPrimary, fontWeight = FontWeight.SemiBold)
                            Text(device.status, color = riskColor(
                                when (device.status) { "SUSPICIOUS" -> "HIGH"; "REVIEW" -> "SUSPICIOUS"; else -> "LOW" }
                            ), fontWeight = FontWeight.Bold, fontSize = 12.sp)
                        }
                        Spacer(Modifier.height(8.dp))
                        Text("RSSI: ${device.rssi} dBm", color = TextSecondary, fontSize = 13.sp)
                        Text("Presence: ${device.presenceDurationSeconds / 60} min ${device.presenceDurationSeconds % 60}s", color = TextSecondary, fontSize = 13.sp)
                        Text("Detected ${device.detectionCount} time(s)", color = TextSecondary, fontSize = 13.sp)
                        Text("Manufacturer info: ${device.manufacturerInfo ?: "Not advertised"}", color = TextSecondary, fontSize = 13.sp)
                        Spacer(Modifier.height(6.dp))
                        Text("Suspicion: ${device.suspicionScore} / 100", color = TextPrimary, fontWeight = FontWeight.Bold)
                        if (device.isDemoDevice) {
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
