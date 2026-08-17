package com.privacyguard.app.ui.screens.scan

import android.Manifest
import android.os.Build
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.google.accompanist.permissions.ExperimentalPermissionsApi
import com.google.accompanist.permissions.rememberMultiplePermissionsState
import com.privacyguard.app.ui.components.SectionCard
import com.privacyguard.app.ui.theme.*

@OptIn(ExperimentalPermissionsApi::class)
@Composable
fun ScanScreen(
    viewModel: ScanViewModel,
    startDemoMode: Boolean,
    onCancelled: () -> Unit,
    onOpenCamera: () -> Unit,
    onScanComplete: (Long) -> Unit
) {
    val uiState by viewModel.uiState.collectAsState()

    var includeOptical by remember { mutableStateOf(true) }
    var demoMode by remember { mutableStateOf(startDemoMode) }

    val blePermissions = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        listOf(Manifest.permission.BLUETOOTH_SCAN, Manifest.permission.BLUETOOTH_CONNECT)
    } else {
        listOf(Manifest.permission.ACCESS_FINE_LOCATION)
    }
    val wifiPermissions = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        listOf(Manifest.permission.NEARBY_WIFI_DEVICES, Manifest.permission.ACCESS_FINE_LOCATION)
    } else {
        listOf(Manifest.permission.ACCESS_FINE_LOCATION)
    }
    val allPermissions = (blePermissions + wifiPermissions).distinct()
    val permissionState = rememberMultiplePermissionsState(permissions = allPermissions)

    LaunchedEffect(uiState.resultSessionId) {
        uiState.resultSessionId?.let { onScanComplete(it) }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(BackgroundDark)
            .verticalScroll(rememberScrollState())
            .padding(20.dp)
    ) {
        Text("SECURITY SCAN", style = MaterialTheme.typography.headlineMedium, color = TextPrimary)
        Spacer(Modifier.height(20.dp))

        if (!uiState.isRunning && uiState.resultSessionId == null) {
            // --- Pre-scan checklist ---
            SectionCard(title = "Scan Configuration") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text("Demo Mode", color = TextPrimary, fontWeight = FontWeight.Medium)
                        Text("Uses clearly labeled sample data instead of live sensors", color = TextSecondary, fontSize = 12.sp)
                    }
                    Switch(checked = demoMode, onCheckedChange = { demoMode = it })
                }
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text("Include Optical Camera Scan", color = TextPrimary, fontWeight = FontWeight.Medium)
                        Text("Optional — opens the camera to look for reflective lens-like regions", color = TextSecondary, fontSize = 12.sp)
                    }
                    Switch(checked = includeOptical, onCheckedChange = { includeOptical = it }, enabled = !demoMode)
                }
            }

            Spacer(Modifier.height(16.dp))

            SectionCard(title = "Scan Stages") {
                ScanStage.values().filter { it != ScanStage.DONE }.forEach { stage ->
                    Row(modifier = Modifier.padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.RadioButtonUnchecked, contentDescription = null, tint = TextSecondary, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(10.dp))
                        Text(stage.label, color = TextSecondary, fontSize = 14.sp)
                    }
                }
            }

            Spacer(Modifier.height(24.dp))

            Button(
                onClick = {
                    if (!demoMode && !permissionState.allPermissionsGranted) {
                        permissionState.launchMultiplePermissionRequest()
                    } else if (!demoMode && includeOptical) {
                        onOpenCamera()
                    } else {
                        viewModel.startScan(
                            demoMode = demoMode,
                            hasBluetoothPermission = demoMode || permissionState.allPermissionsGranted,
                            hasWifiPermission = demoMode || permissionState.allPermissionsGranted,
                            locationLabel = null
                        )
                    }
                },
                modifier = Modifier.fillMaxWidth().height(52.dp),
                colors = ButtonDefaults.buttonColors(containerColor = AccentCyan, contentColor = BackgroundDark)
            ) {
                Text(
                    if (!demoMode && !permissionState.allPermissionsGranted) "GRANT PERMISSIONS & START"
                    else "START SECURITY SCAN",
                    fontWeight = FontWeight.Bold
                )
            }

            if (!demoMode && !permissionState.allPermissionsGranted) {
                Spacer(Modifier.height(10.dp))
                Text(
                    "PrivacyGuard needs Bluetooth and Wi-Fi/location permissions to scan for nearby devices and networks. These are used only on-device for detection — nothing is uploaded.",
                    color = TextSecondary, fontSize = 12.sp
                )
            }
        } else {
            // --- In-progress / results transition UI ---
            SectionCard {
                Text("Progress: ${uiState.progressPercent}%", color = TextPrimary, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(10.dp))
                LinearProgressIndicator(
                    progress = uiState.progressPercent / 100f,
                    modifier = Modifier.fillMaxWidth().height(8.dp),
                    color = AccentCyan,
                    trackColor = SurfaceElevated
                )
                Spacer(Modifier.height(18.dp))
                ScanStage.values().filter { it != ScanStage.DONE }.forEach { stage ->
                    val done = uiState.completedStages.contains(stage)
                    val active = uiState.currentStage == stage
                    Row(modifier = Modifier.padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            when {
                                done -> Icons.Default.CheckCircle
                                active -> Icons.Default.RadioButtonChecked
                                else -> Icons.Default.RadioButtonUnchecked
                            },
                            contentDescription = null,
                            tint = when {
                                done -> RiskLow
                                active -> AccentCyan
                                else -> TextSecondary
                            },
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(10.dp))
                        Text(stage.label, color = if (done || active) TextPrimary else TextSecondary, fontSize = 14.sp)
                    }
                }
                if (uiState.statusMessage.isNotBlank()) {
                    Spacer(Modifier.height(12.dp))
                    Text(uiState.statusMessage, color = TextSecondary, fontSize = 13.sp)
                }
            }

            Spacer(Modifier.height(24.dp))

            if (uiState.isRunning) {
                OutlinedButton(
                    onClick = {
                        viewModel.cancelScan()
                        onCancelled()
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Cancel Scan")
                }
            }
        }
    }
}
