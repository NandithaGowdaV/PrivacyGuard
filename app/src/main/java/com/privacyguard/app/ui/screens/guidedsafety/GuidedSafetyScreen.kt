package com.privacyguard.app.ui.screens.guidedsafety

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.background
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.privacyguard.app.ui.components.SectionCard
import com.privacyguard.app.ui.theme.*

private data class SafetyStep(val title: String, val body: String)

private val steps = listOf(
    SafetyStep("Move away from the suspected area", "Calmly relocate to a common or public area while you review the findings."),
    SafetyStep("Do not touch or dismantle unknown devices", "Avoid physically interfering with anything you find — this preserves evidence and avoids damage or injury."),
    SafetyStep("Capture photographs / evidence if safe", "Use your phone's camera to document what you found, if it is safe to do so."),
    SafetyStep("Review the detected device information", "Open the Bluetooth and Wi-Fi detail screens from your scan results to see exactly what was flagged and why."),
    SafetyStep("Document the incident", "Save an incident report (PDF) with your notes from the scan results screen."),
    SafetyStep("Contact property management / security / authorities if necessary", "If you believe there is a genuine safety concern, share the incident report with the appropriate contact.")
)

@Composable
fun GuidedSafetyScreen(onBack: () -> Unit) {
    var stepIndex by remember { mutableStateOf(0) }
    val step = steps[stepIndex]

    Column(
        modifier = Modifier.fillMaxSize().background(BackgroundDark).padding(20.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Column {
            Text("THREAT RESPONSE", style = MaterialTheme.typography.headlineMedium, color = TextPrimary)
            Spacer(Modifier.height(6.dp))
            Text("Guided Safety • Step ${stepIndex + 1} of ${steps.size}", color = TextSecondary, fontSize = 13.sp)
            Spacer(Modifier.height(24.dp))

            SectionCard {
                Text("Step ${stepIndex + 1}", color = AccentCyan, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                Spacer(Modifier.height(8.dp))
                Text(step.title, color = TextPrimary, style = MaterialTheme.typography.titleLarge)
                Spacer(Modifier.height(10.dp))
                Text(step.body, color = TextSecondary, fontSize = 14.sp)
            }
        }

        Column {
            LinearProgressIndicator(
                progress = (stepIndex + 1) / steps.size.toFloat(),
                modifier = Modifier.fillMaxWidth().height(6.dp),
                color = AccentCyan,
                trackColor = SurfaceElevated
            )
            Spacer(Modifier.height(16.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                OutlinedButton(
                    onClick = { if (stepIndex > 0) stepIndex-- },
                    enabled = stepIndex > 0
                ) { Text("PREVIOUS") }

                if (stepIndex < steps.lastIndex) {
                    Button(
                        onClick = { stepIndex++ },
                        colors = ButtonDefaults.buttonColors(containerColor = AccentCyan, contentColor = BackgroundDark)
                    ) { Text("NEXT STEP") }
                } else {
                    Button(
                        onClick = onBack,
                        colors = ButtonDefaults.buttonColors(containerColor = RiskLow)
                    ) { Text("COMPLETE") }
                }
            }
            Spacer(Modifier.height(10.dp))
            TextButton(onClick = onBack, modifier = Modifier.align(Alignment.CenterHorizontally)) { Text("Exit Guided Safety") }
        }
    }
}
