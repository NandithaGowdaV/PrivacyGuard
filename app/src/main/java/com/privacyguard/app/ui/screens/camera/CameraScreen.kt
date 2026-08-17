package com.privacyguard.app.ui.screens.camera

import android.Manifest
import android.content.pm.PackageManager
import androidx.camera.core.*
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.compose.ui.platform.LocalLifecycleOwner
import com.privacyguard.app.detection.OpticalFindingResult
import com.privacyguard.app.detection.camera.OpticalAnalyzer
import com.privacyguard.app.ui.theme.*
import java.util.concurrent.Executors

/**
 * MODULE 5 — Camera / Optical Hidden-Camera Assistance.
 * Live CameraX preview with a real per-frame heuristic analysis (see [OpticalAnalyzer]),
 * drawing candidate boxes as they're found and letting the user finish the scan with
 * the top candidates carried back into the overall security scan / results.
 */
@Composable
fun CameraScreen(
    onFinish: (List<OpticalFindingResult>) -> Unit,
    onCancel: () -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val viewModel: CameraViewModel = androidx.lifecycle.viewmodel.compose.viewModel()
    val uiState by viewModel.uiState.collectAsState()

    val hasCameraPermission = ContextCompat.checkSelfPermission(
        context, Manifest.permission.CAMERA
    ) == PackageManager.PERMISSION_GRANTED

    val sensitivity = remember { com.privacyguard.app.util.AppPreferences(context).scanSensitivity }
    // Settings sensitivity (0=Low,1=Balanced,2=High) maps to a minimum confidence threshold:
    // higher sensitivity surfaces more candidates at the cost of more false positives.
    val minConfidence = when (sensitivity) { 0 -> 60; 2 -> 25; else -> 40 }

    var camera by remember { mutableStateOf<Camera?>(null) }
    val analyzer = remember { OpticalAnalyzer() }
    val analysisExecutor = remember { Executors.newSingleThreadExecutor() }

    DisposableEffect(Unit) {
        onDispose { analysisExecutor.shutdown() }
    }

    Box(modifier = Modifier.fillMaxSize().background(BackgroundDark)) {
        if (!hasCameraPermission) {
            Column(
                modifier = Modifier.fillMaxSize().padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Icon(Icons.Default.CameraAlt, contentDescription = null, tint = TextSecondary, modifier = Modifier.size(48.dp))
                Spacer(Modifier.height(12.dp))
                Text("Camera permission is required for optical scanning.", color = TextPrimary, textAlign = androidx.compose.ui.text.style.TextAlign.Center)
                Spacer(Modifier.height(16.dp))
                Button(onClick = onCancel) { Text("Go Back") }
            }
            return@Box
        }

        AndroidView(
            modifier = Modifier.fillMaxSize(),
            factory = { ctx ->
                val previewView = PreviewView(ctx)
                val cameraProviderFuture = ProcessCameraProvider.getInstance(ctx)
                cameraProviderFuture.addListener({
                    val cameraProvider = cameraProviderFuture.get()
                    val preview = Preview.Builder().build().also {
                        it.setSurfaceProvider(previewView.surfaceProvider)
                    }
                    val imageAnalysis = ImageAnalysis.Builder()
                        .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                        .build()
                    imageAnalysis.setAnalyzer(analysisExecutor) { imageProxy ->
                        try {
                            val findings = analyzer.analyzeFrame(imageProxy, minConfidence)
                            viewModel.onFrameAnalyzed(findings)
                        } finally {
                            imageProxy.close()
                        }
                    }
                    val selector = CameraSelector.DEFAULT_BACK_CAMERA
                    try {
                        cameraProvider.unbindAll()
                        camera = cameraProvider.bindToLifecycle(
                            lifecycleOwner, selector, preview, imageAnalysis
                        )
                    } catch (_: Exception) {
                        // Camera unavailable (in use elsewhere, emulator without camera, etc.)
                    }
                }, ContextCompat.getMainExecutor(ctx))
                previewView
            }
        )

        // Overlay: candidate boxes drawn over the live preview.
        Canvas(modifier = Modifier.fillMaxSize()) {
            uiState.latestFindings.forEach { finding ->
                val left = finding.boxLeft * size.width
                val top = finding.boxTop * size.height
                val right = finding.boxRight * size.width
                val bottom = finding.boxBottom * size.height
                val color = when {
                    finding.confidence >= 70 -> Color(0xFFEF4444)
                    finding.confidence >= 50 -> Color(0xFFF59E0B)
                    else -> Color(0xFF22D3EE)
                }
                drawRect(
                    color = color,
                    topLeft = Offset(left, top),
                    size = Size(right - left, bottom - top),
                    style = Stroke(width = 4f)
                )
            }
        }

        // Top instructions bar
        Column(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .background(Color.Black.copy(alpha = 0.55f))
                .padding(16.dp)
        ) {
            Text("OPTICAL SCAN", color = AccentCyan, fontWeight = FontWeight.Bold, fontSize = 13.sp)
            Spacer(Modifier.height(4.dp))
            Text(
                "Slowly scan the room. Point the camera at suspicious objects — small reflective, lens-like regions will be outlined.",
                color = Color.White, fontSize = 12.sp
            )
        }

        // Bottom controls
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .background(Color.Black.copy(alpha = 0.55f))
                .padding(16.dp)
        ) {
            if (uiState.bestFindingsThisSession.isNotEmpty()) {
                Text(
                    "${uiState.bestFindingsThisSession.size} possible candidate(s) found this session",
                    color = Color.White, fontSize = 13.sp
                )
                Spacer(Modifier.height(10.dp))
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                OutlinedButton(onClick = onCancel) {
                    Text("Cancel")
                }
                Button(
                    onClick = {
                        val torchOn = viewModel.toggleFlashlight()
                        camera?.cameraControl?.enableTorch(torchOn)
                    }
                ) {
                    Icon(
                        if (uiState.flashlightOn) Icons.Default.FlashOn else Icons.Default.FlashOff,
                        contentDescription = "Toggle flashlight"
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(if (uiState.flashlightOn) "Flash On" else "Flash Off")
                }
                Button(
                    onClick = { onFinish(uiState.bestFindingsThisSession) },
                    colors = ButtonDefaults.buttonColors(containerColor = AccentCyan, contentColor = BackgroundDark)
                ) {
                    Text("Finish Scan")
                }
            }
        }
    }
}
