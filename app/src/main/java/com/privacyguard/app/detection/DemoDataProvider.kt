package com.privacyguard.app.detection

/**
 * DEMO MODE data. Everything produced here is explicitly labeled as demo data
 * (isDemoDevice / isDemoNetwork / isDemoFinding = true) and the UI must always
 * show a "DEMO MODE" badge whenever this data is displayed. This lets the app be
 * demonstrated (e.g. for a college presentation) without a real suspicious device
 * present, without ever silently faking a REAL SCAN result.
 */
object DemoDataProvider {

    fun demoBleDevices(nowMillis: Long): List<BleDeviceResult> = listOf(
        BleDeviceResult(
            address = "DE:MO:00:00:01",
            name = null,
            rssi = -41,
            manufacturerInfo = null,
            firstSeenMillis = nowMillis - 240_000,
            lastSeenMillis = nowMillis,
            detectionCount = 7,
            presenceDurationSeconds = 240,
            isKnownDeviceType = false,
            suspicionScore = 78,
            status = DeviceStatus.SUSPICIOUS,
            isDemoDevice = true
        ),
        BleDeviceResult(
            address = "DE:MO:00:00:02",
            name = "Demo Wireless Earbuds",
            rssi = -63,
            manufacturerInfo = "Manufacturer ID: 0x004C",
            firstSeenMillis = nowMillis - 60_000,
            lastSeenMillis = nowMillis,
            detectionCount = 2,
            presenceDurationSeconds = 60,
            isKnownDeviceType = true,
            suspicionScore = 12,
            status = DeviceStatus.NORMAL,
            isDemoDevice = true
        ),
        BleDeviceResult(
            address = "DE:MO:00:00:03",
            name = null,
            rssi = -58,
            manufacturerInfo = null,
            firstSeenMillis = nowMillis - 90_000,
            lastSeenMillis = nowMillis,
            detectionCount = 3,
            presenceDurationSeconds = 90,
            isKnownDeviceType = false,
            suspicionScore = 42,
            status = DeviceStatus.REVIEW,
            isDemoDevice = true
        )
    )

    fun demoWifiObservations(): List<WifiObservationResult> = listOf(
        WifiObservationResult(
            ssid = "Demo_Hotel_Guest",
            bssid = "AA:BB:CC:00:11:22",
            signalDbm = -40,
            frequencyMHz = 2437,
            securityType = "WPA2",
            isCurrentNetwork = true,
            isUnusual = false,
            reasonFlags = emptyList(),
            isDemoNetwork = true
        ),
        WifiObservationResult(
            ssid = "Demo_Unknown_IoT_5G",
            bssid = "AA:BB:CC:00:11:99",
            signalDbm = -38,
            frequencyMHz = 5220,
            securityType = "Open",
            isCurrentNetwork = false,
            isUnusual = true,
            reasonFlags = listOf("open_security", "unusually_strong_signal"),
            isDemoNetwork = true
        ),
        WifiObservationResult(
            ssid = null,
            bssid = "AA:BB:CC:00:11:AB",
            signalDbm = -55,
            frequencyMHz = 2412,
            securityType = "WPA2",
            isCurrentNetwork = false,
            isUnusual = true,
            reasonFlags = listOf("hidden_ssid"),
            isDemoNetwork = true
        )
    )

    fun demoOpticalFindings(): List<OpticalFindingResult> = listOf(
        OpticalFindingResult(
            confidence = 78,
            regionDescription = "upper-right area of frame",
            possibleExplanation = "Reflective object / camera lens / glass surface",
            evidenceImagePath = null,
            boxLeft = 0.68f, boxTop = 0.15f, boxRight = 0.82f, boxBottom = 0.30f,
            isDemoFinding = true
        ),
        OpticalFindingResult(
            confidence = 51,
            regionDescription = "middle-center area of frame",
            possibleExplanation = "Reflective object / smoke detector sensor / glass surface",
            evidenceImagePath = null,
            boxLeft = 0.42f, boxTop = 0.44f, boxRight = 0.56f, boxBottom = 0.58f,
            isDemoFinding = true
        )
    )
}
