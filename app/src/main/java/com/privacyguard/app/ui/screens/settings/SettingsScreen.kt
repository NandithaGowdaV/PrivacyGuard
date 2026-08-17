package com.privacyguard.app.ui.screens.settings

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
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
import androidx.core.content.ContextCompat
import com.privacyguard.app.BuildConfig
import com.privacyguard.app.permissions.PermissionManager
import com.privacyguard.app.ui.components.SectionCard
import com.privacyguard.app.ui.components.StatusRow
import com.privacyguard.app.ui.theme.*

@Composable
fun SettingsScreen(viewModel: SettingsViewModel, onBack: () -> Unit) {
    val uiState by viewModel.uiState.collectAsState()
    val context = LocalContext.current
    var showClearConfirm by remember { mutableStateOf(false) }
    var showAbout by remember { mutableStateOf(false) }

    fun granted(permissions: Array<String>) = permissions.all {
        ContextCompat.checkSelfPermission(context, it) == PackageManager.PERMISSION_GRANTED
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(BackgroundDark)
            .verticalScroll(rememberScrollState())
            .padding(20.dp)
    ) {
        Text("SETTINGS", style = MaterialTheme.typography.headlineMedium, color = TextPrimary)
        Spacer(Modifier.height(20.dp))

        SectionCard(title = "Notifications") {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("Real-time alert notifications", color = TextPrimary)
                Switch(checked = uiState.notificationsEnabled, onCheckedChange = { viewModel.setNotifications(it) })
            }
        }

        Spacer(Modifier.height(14.dp))

        SectionCard(title = "Permission Status") {
            StatusRow("Bluetooth", if (granted(PermissionManager.bluetoothPermissions())) "Granted" else "Not granted",
                if (granted(PermissionManager.bluetoothPermissions())) RiskLow else RiskMedium)
            StatusRow("Wi-Fi / Location", if (granted(PermissionManager.wifiPermissions())) "Granted" else "Not granted",
                if (granted(PermissionManager.wifiPermissions())) RiskLow else RiskMedium)
            StatusRow("Camera", if (granted(PermissionManager.cameraPermissions())) "Granted" else "Not granted",
                if (granted(PermissionManager.cameraPermissions())) RiskLow else RiskMedium)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                StatusRow("Notifications", if (granted(PermissionManager.notificationPermissions())) "Granted" else "Not granted",
                    if (granted(PermissionManager.notificationPermissions())) RiskLow else RiskMedium)
            }
            Spacer(Modifier.height(8.dp))
            Text("Permissions are managed through your device's App Info screen.", color = TextSecondary, fontSize = 12.sp)
        }

        Spacer(Modifier.height(14.dp))

        SectionCard(title = "Scan Sensitivity") {
            val labels = listOf("Low", "Balanced", "High")
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                labels.forEachIndexed { index, label ->
                    FilterChip(
                        selected = uiState.scanSensitivity == index,
                        onClick = { viewModel.setSensitivity(index) },
                        label = { Text(label) }
                    )
                }
            }
            Spacer(Modifier.height(6.dp))
            Text("Higher sensitivity surfaces more optical/BLE candidates at the cost of more false positives.", color = TextSecondary, fontSize = 12.sp)
        }

        Spacer(Modifier.height(14.dp))

        SectionCard(title = "Data & Storage") {
            Text("All scan data is stored locally on this device only. Nothing is uploaded to a server.", color = TextSecondary, fontSize = 13.sp)
            Spacer(Modifier.height(10.dp))
            OutlinedButton(onClick = { showClearConfirm = true }, modifier = Modifier.fillMaxWidth()) {
                Text("Clear Scan History", color = RiskHigh)
            }
        }

        Spacer(Modifier.height(14.dp))

        SectionCard(title = "About") {
            Text(
                "This application provides surveillance detection assistance based on smartphone-accessible signals and visual analysis. Results are indicators and should not be treated as definitive proof of surveillance.",
                color = TextSecondary, fontSize = 13.sp
            )
            Spacer(Modifier.height(10.dp))
            Text("Version ${BuildConfig.VERSION_NAME}", color = TextSecondary, fontSize = 12.sp)
        }

        Spacer(Modifier.height(20.dp))
        TextButton(onClick = onBack) { Text("Back") }
    }

    if (showClearConfirm) {
        AlertDialog(
            onDismissRequest = { showClearConfirm = false },
            title = { Text("Clear all scan history?") },
            text = { Text("This permanently deletes all stored scans, findings, and incident reports.") },
            confirmButton = {
                TextButton(onClick = { viewModel.clearHistory(); showClearConfirm = false }) {
                    Text("Clear", color = RiskHigh)
                }
            },
            dismissButton = { TextButton(onClick = { showClearConfirm = false }) { Text("Cancel") } }
        )
    }
}
