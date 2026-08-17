package com.privacyguard.app.util

import android.Manifest
import android.app.NotificationManager
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.privacyguard.app.MainActivity
import com.privacyguard.app.PrivacyGuardApp
import android.app.PendingIntent
import android.content.Intent

/** Fires a real Android notification for MODULE 7 — Real-Time Alerts, when permitted. */
object AlertNotifier {

    fun notifySuspicious(context: Context, riskLevel: String, score: Int) {
        val hasPermission = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
        } else true
        if (!hasPermission) return

        val title = if (riskLevel == "HIGH") "\uD83D\uDEA8 High risk activity detected" else "\u26A0 Suspicious device detected"
        val text = "Scan finished with a risk score of $score/100. Tap to review the results."

        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            context, 0, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, PrivacyGuardApp.ALERT_CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_dialog_alert)
            .setContentTitle(title)
            .setContentText(text)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)
            .build()

        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        try {
            manager.notify(1001, notification)
        } catch (_: SecurityException) {
            // Permission revoked between check and notify — fail silently, never crash.
        }
    }
}
