package com.privacyguard.app

import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager
import android.os.Build
import com.privacyguard.app.data.repository.ScanRepository

class PrivacyGuardApp : Application() {

    lateinit var scanRepository: ScanRepository
        private set

    override fun onCreate() {
        super.onCreate()
        scanRepository = ScanRepository(this)
        createNotificationChannel()
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                ALERT_CHANNEL_ID,
                "Security Alerts",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Alerts for suspicious devices or activity found during a scan."
            }
            val manager = getSystemService(NotificationManager::class.java)
            manager?.createNotificationChannel(channel)
        }
    }

    companion object {
        const val ALERT_CHANNEL_ID = "privacyguard_alerts"
    }
}
