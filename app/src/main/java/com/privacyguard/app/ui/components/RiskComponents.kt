package com.privacyguard.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.privacyguard.app.ui.theme.*

fun riskColor(level: String): Color = when (level) {
    "HIGH" -> RiskHigh
    "SUSPICIOUS" -> RiskMedium
    else -> RiskLow
}

fun riskEmoji(level: String): String = when (level) {
    "HIGH" -> "\uD83D\uDD34" // red circle
    "SUSPICIOUS" -> "\uD83D\uDFE1" // yellow circle
    else -> "\uD83D\uDFE2" // green circle
}

fun riskLabel(level: String): String = when (level) {
    "HIGH" -> "HIGH RISK"
    "SUSPICIOUS" -> "SUSPICIOUS"
    else -> "NO THREATS DETECTED"
}

@Composable
fun RiskBadge(level: String, modifier: Modifier = Modifier) {
    val color = riskColor(level)
    Row(
        modifier = modifier
            .background(color.copy(alpha = 0.14f), RoundedCornerShape(20.dp))
            .padding(horizontal = 14.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .background(color, CircleShape)
        )
        Spacer(Modifier.width(8.dp))
        Text(riskLabel(level), color = color, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
    }
}

@Composable
fun DemoModeBadge(modifier: Modifier = Modifier) {
    Row(
        modifier = modifier
            .background(AccentCyan.copy(alpha = 0.15f), RoundedCornerShape(20.dp))
            .padding(horizontal = 12.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text("DEMO MODE", color = AccentCyan, fontWeight = FontWeight.Bold, fontSize = 11.sp)
    }
}

@Composable
fun SectionCard(
    title: String? = null,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = SurfaceDark),
        shape = RoundedCornerShape(16.dp)
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            if (title != null) {
                Text(title, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                Spacer(Modifier.height(10.dp))
            }
            content()
        }
    }
}

@Composable
fun ScoreGauge(score: Int, riskLevel: String, modifier: Modifier = Modifier) {
    val color = riskColor(riskLevel)
    Column(modifier = modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            modifier = Modifier
                .size(150.dp)
                .background(color.copy(alpha = 0.10f), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text("$score", fontSize = 44.sp, fontWeight = FontWeight.Bold, color = color)
                Text("/ 100", fontSize = 13.sp, color = TextSecondary)
            }
        }
    }
}

@Composable
fun StatusRow(label: String, value: String, valueColor: Color = TextPrimary) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, color = TextSecondary, fontSize = 14.sp)
        Text(value, color = valueColor, fontSize = 14.sp, fontWeight = FontWeight.Medium)
    }
}
