package com.privacyguard.app.detection.bluetooth

import android.annotation.SuppressLint
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothManager
import android.bluetooth.le.ScanCallback
import android.bluetooth.le.ScanResult
import android.bluetooth.le.ScanSettings
import android.content.Context
import android.os.SystemClock
import com.privacyguard.app.detection.BleDeviceResult
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.flow

/**
 * Wraps Android's BluetoothLeScanner to perform a timed BLE scan and produce
 * suspicion-scored results. This is real hardware/OS BLE scanning — not simulated —
 * gated behind runtime permission checks so it never crashes if permissions or
 * Bluetooth itself are unavailable.
 */
sealed class BleScanState {
    data class Progress(val devicesFound: Int) : BleScanState()
    data class Complete(val devices: List<BleDeviceResult>) : BleScanState()
    data class Unavailable(val reason: String) : BleScanState()
}

class BleScanner(private val context: Context) {

    private val bluetoothManager: BluetoothManager? =
        context.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager
    private val adapter: BluetoothAdapter? get() = bluetoothManager?.adapter

    fun isBluetoothSupported(): Boolean = adapter != null
    fun isBluetoothEnabled(): Boolean = adapter?.isEnabled == true

    /**
     * Runs a scan for [durationMillis] and emits a final [BleScanState.Complete] with
     * every distinct device seen, its persistence duration, detection count, and a
     * suspicion score computed by [BleSuspicionCalculator]. Emits [BleScanState.Unavailable]
     * immediately if Bluetooth hardware/permissions are not usable.
     */
    @SuppressLint("MissingPermission")
    fun scan(durationMillis: Long, hasPermission: Boolean) = flow {
        val bt = adapter
        if (!hasPermission) {
            emit(BleScanState.Unavailable("Bluetooth permission not granted."))
            return@flow
        }
        if (bt == null) {
            emit(BleScanState.Unavailable("This device does not support Bluetooth."))
            return@flow
        }
        if (!bt.isEnabled) {
            emit(BleScanState.Unavailable("Bluetooth is currently disabled. Enable Bluetooth to perform BLE scanning."))
            return@flow
        }
        val scanner = bt.bluetoothLeScanner
        if (scanner == null) {
            emit(BleScanState.Unavailable("BLE scanning is not available on this device."))
            return@flow
        }

        val tracker = HashMap<String, MutableDeviceTrack>()

        val results = callbackFlow {
            val callback = object : ScanCallback() {
                override fun onScanResult(callbackType: Int, result: ScanResult) {
                    trySend(result)
                }
                override fun onBatchScanResults(results: MutableList<ScanResult>) {
                    results.forEach { trySend(it) }
                }
                override fun onScanFailed(errorCode: Int) {
                    close(IllegalStateException("BLE scan failed with error code $errorCode"))
                }
            }
            val settings = ScanSettings.Builder()
                .setScanMode(ScanSettings.SCAN_MODE_LOW_LATENCY)
                .build()
            try {
                scanner.startScan(null, settings, callback)
            } catch (t: SecurityException) {
                close(t)
            }
            awaitClose {
                try { scanner.stopScan(callback) } catch (_: SecurityException) { }
            }
        }

        try {
            withTimeoutOrNull(durationMillis) {
                results.collect { result ->
                    val now = SystemClock.elapsedRealtime()
                    val address = result.device.address
                    val name = try { result.device.name } catch (_: SecurityException) { null }
                    val manufacturerInfo = extractManufacturerInfo(result)
                    val track = tracker.getOrPut(address) {
                        MutableDeviceTrack(firstSeenElapsed = now)
                    }
                    track.lastSeenElapsed = now
                    track.detectionCount += 1
                    track.lastRssi = result.rssi
                    track.name = name ?: track.name
                    track.manufacturerInfo = manufacturerInfo ?: track.manufacturerInfo
                    emit(BleScanState.Progress(tracker.size))
                }
            }
        } catch (t: Exception) {
            emit(BleScanState.Unavailable(t.message ?: "Bluetooth scan could not complete."))
            return@flow
        }

        val nowWall = System.currentTimeMillis()
        val elapsedStart = SystemClock.elapsedRealtime()
        val devices = tracker.map { (address, track) ->
            val presenceSeconds = ((track.lastSeenElapsed - track.firstSeenElapsed) / 1000L).coerceAtLeast(1)
            val isKnown = BleSuspicionCalculator.looksLikeKnownAccessory(track.name)
            val calc = BleSuspicionCalculator.calculate(
                BleSuspicionCalculator.Input(
                    name = track.name,
                    rssi = track.lastRssi,
                    detectionCount = track.detectionCount,
                    presenceDurationSeconds = presenceSeconds,
                    isKnownDeviceType = isKnown,
                    hasManufacturerInfo = track.manufacturerInfo != null
                )
            )
            BleDeviceResult(
                address = address,
                name = track.name,
                rssi = track.lastRssi,
                manufacturerInfo = track.manufacturerInfo,
                firstSeenMillis = nowWall - (elapsedStart - track.firstSeenElapsed),
                lastSeenMillis = nowWall - (elapsedStart - track.lastSeenElapsed),
                detectionCount = track.detectionCount,
                presenceDurationSeconds = presenceSeconds,
                isKnownDeviceType = isKnown,
                suspicionScore = calc.score,
                status = calc.status
            )
        }.sortedByDescending { it.suspicionScore }

        emit(BleScanState.Complete(devices))
    }

    @SuppressLint("MissingPermission")
    private fun extractManufacturerInfo(result: ScanResult): String? {
        val record = result.scanRecord ?: return null
        val manufacturerData = record.manufacturerSpecificData
        if (manufacturerData != null && manufacturerData.size() > 0) {
            val id = manufacturerData.keyAt(0)
            return "Manufacturer ID: 0x${id.toString(16).uppercase()}"
        }
        return null
    }

    private data class MutableDeviceTrack(
        val firstSeenElapsed: Long,
        var lastSeenElapsed: Long = firstSeenElapsed,
        var detectionCount: Int = 0,
        var lastRssi: Int = -100,
        var name: String? = null,
        var manufacturerInfo: String? = null
    )
}
