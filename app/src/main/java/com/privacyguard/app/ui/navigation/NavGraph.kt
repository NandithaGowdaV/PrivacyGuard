package com.privacyguard.app.ui.navigation

object Routes {
    const val HOME = "home"
    const val SCAN = "scan"
    const val CAMERA_SCAN = "camera_scan/{forPipeline}"
    const val RESULTS = "results/{sessionId}"
    const val BLUETOOTH_DETAIL = "bluetooth/{sessionId}"
    const val WIFI_DETAIL = "wifi/{sessionId}"
    const val HISTORY = "history"
    const val REPORTS = "reports"
    const val GUIDED_SAFETY = "guided_safety"
    const val PRIVACY_SHIELD = "privacy_shield"
    const val SETTINGS = "settings"

    fun results(sessionId: Long) = "results/$sessionId"
    fun bluetoothDetail(sessionId: Long) = "bluetooth/$sessionId"
    fun wifiDetail(sessionId: Long) = "wifi/$sessionId"
    fun cameraScan(forPipeline: Boolean) = "camera_scan/$forPipeline"
}
