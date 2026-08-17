package com.privacyguard.app.ui.screens.privacyshield

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.hardware.camera2.CameraManager
import androidx.compose.animation.core.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.background
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.privacyguard.app.ui.components.SectionCard
import com.privacyguard.app.ui.theme.*

/**
 * MODULE 9 — Privacy Shield.
 * Non-destructive privacy assistance only: it can turn on the flashlight and show a
 * bright full-screen pattern to help the user see and physically cover a suspected
 * lens. It never attempts to disable or interfere with another device.
 */
@Composable
fun PrivacyShieldScreen(onOpenCameraScan: () -> Unit, onBack: () -> Unit) {
    val context = LocalContext.current
    var torchOn by remember { mutableStateOf(false) }
    var fullScreenMode by remember { mutableStateOf(false) }

    val infiniteTransition = rememberInfiniteTransition(label = "pulse")
    val pulse by infiniteTransition.animateFloat(
        initialValue = 0.85f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(900), RepeatMode.Reverse),
        label = "pulseAlpha"
    )

    if (fullScreenMode) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.White.copy(alpha = pulse)),
            contentAlignment = Alignment.BottomCenter
        ) {
            Button(
                onClick = { fullScreenMode = false },
                modifier = Modifier.padding(32.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Color.Black, contentColor = Color.White)
            ) { Text("EXIT BRIGHT SCREEN") }
        }
        return
    }

    Column(modifier = Modifier.fillMaxSize().background(BackgroundDark).padding(20.dp)) {
        Text("PRIVACY SHIELD", style = MaterialTheme.typography.headlineMedium, color = TextPrimary)
        Spacer(Modifier.height(8.dp))
        Text(
            "This feature provides visual and practical privacy assistance. It does not disable or interfere with external devices.",
            color = TextSecondary, fontSize = 13.sp
        )
        Spacer(Modifier.height(20.dp))

        SectionCard(title = "Flashlight") {
            Text("Use the flashlight to help spot small reflective lenses in a darkened area.", color = TextSecondary, fontSize = 13.sp)
            Spacer(Modifier.height(12.dp))
            Button(
                onClick = {
                    val hasPermission = ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
                    if (hasPermission) {
                        torchOn = !torchOn
                        toggleTorch(context, torchOn)
                    }
                },
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (torchOn) AccentCyan else SurfaceElevated,
                    contentColor = if (torchOn) BackgroundDark else TextPrimary
                )
            ) {
                Icon(if (torchOn) Icons.Default.FlashOn else Icons.Default.FlashOff, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text(if (torchOn) "FLASHLIGHT ON" else "TURN ON FLASHLIGHT")
            }
        }

        Spacer(Modifier.height(16.dp))

        SectionCard(title = "Bright Screen Pattern") {
            Text("Display a full-screen bright pattern — useful as a light source or visual reference while inspecting an object closely.", color = TextSecondary, fontSize = 13.sp)
            Spacer(Modifier.height(12.dp))
            Button(onClick = { fullScreenMode = true }, modifier = Modifier.fillMaxWidth()) {
                Text("ACTIVATE BRIGHT SCREEN")
            }
        }

        Spacer(Modifier.height(16.dp))

        SectionCard(title = "Physically Covering a Suspected Camera") {
            Text(
                "If you have located a suspected lens, you can temporarily cover it with opaque tape, a sticky note, " +
                    "or by placing an object in front of it. This is a physical, non-destructive action you control directly.",
                color = TextSecondary, fontSize = 13.sp
            )
        }

        Spacer(Modifier.height(16.dp))

        Button(
            onClick = onOpenCameraScan,
            modifier = Modifier.fillMaxWidth().height(50.dp),
            colors = ButtonDefaults.buttonColors(containerColor = AccentCyan, contentColor = BackgroundDark)
        ) {
            Text("OPEN OPTICAL SCAN", fontWeight = FontWeight.Bold)
        }

        Spacer(Modifier.height(16.dp))
        TextButton(onClick = onBack) { Text("Back") }
    }
}

private fun toggleTorch(context: Context, on: Boolean) {
    try {
        val cameraManager = context.getSystemService(Context.CAMERA_SERVICE) as CameraManager
        val cameraId = cameraManager.cameraIdList.firstOrNull { id ->
            cameraManager.getCameraCharacteristics(id)
                .get(android.hardware.camera2.CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
        } ?: return
        cameraManager.setTorchMode(cameraId, on)
    } catch (_: Exception) {
        // Torch unavailable on this device/state — fail silently, never crash.
    }
}
