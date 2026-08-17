package com.privacyguard.app.detection

import com.privacyguard.app.detection.bluetooth.BleSuspicionCalculator
import org.junit.Assert.*
import org.junit.Test

class BleSuspicionCalculatorTest {

    @Test
    fun `unnamed strong-signal persistent device is classified SUSPICIOUS`() {
        val result = BleSuspicionCalculator.calculate(
            BleSuspicionCalculator.Input(
                name = null,
                rssi = -40,
                detectionCount = 6,
                presenceDurationSeconds = 200,
                isKnownDeviceType = false,
                hasManufacturerInfo = false
            )
        )
        assertEquals(DeviceStatus.SUSPICIOUS, result.status)
        assertTrue(result.score >= 65)
        assertTrue(result.reasons.isNotEmpty())
    }

    @Test
    fun `known accessory with weak signal and brief presence is classified NORMAL`() {
        val result = BleSuspicionCalculator.calculate(
            BleSuspicionCalculator.Input(
                name = "My Wireless Earbuds",
                rssi = -80,
                detectionCount = 1,
                presenceDurationSeconds = 10,
                isKnownDeviceType = true,
                hasManufacturerInfo = true
            )
        )
        assertEquals(DeviceStatus.NORMAL, result.status)
    }

    @Test
    fun `score is always clamped between 0 and 100`() {
        val worstCase = BleSuspicionCalculator.calculate(
            BleSuspicionCalculator.Input(
                name = null, rssi = -20, detectionCount = 50,
                presenceDurationSeconds = 10_000, isKnownDeviceType = false, hasManufacturerInfo = false
            )
        )
        assertTrue(worstCase.score in 0..100)

        val bestCase = BleSuspicionCalculator.calculate(
            BleSuspicionCalculator.Input(
                name = "Known Speaker", rssi = -95, detectionCount = 1,
                presenceDurationSeconds = 1, isKnownDeviceType = true, hasManufacturerInfo = true
            )
        )
        assertTrue(bestCase.score in 0..100)
    }

    @Test
    fun `looksLikeKnownAccessory matches common accessory tokens`() {
        assertTrue(BleSuspicionCalculator.looksLikeKnownAccessory("Sony WH-1000XM4 Headphones"))
        assertTrue(BleSuspicionCalculator.looksLikeKnownAccessory("Galaxy Watch5"))
        assertFalse(BleSuspicionCalculator.looksLikeKnownAccessory(null))
        assertFalse(BleSuspicionCalculator.looksLikeKnownAccessory("XJ-4471"))
    }

    @Test
    fun `calculation is deterministic for identical input`() {
        val input = BleSuspicionCalculator.Input(
            name = null, rssi = -55, detectionCount = 4,
            presenceDurationSeconds = 90, isKnownDeviceType = false, hasManufacturerInfo = false
        )
        val first = BleSuspicionCalculator.calculate(input)
        val second = BleSuspicionCalculator.calculate(input)
        assertEquals(first.score, second.score)
        assertEquals(first.status, second.status)
    }
}
