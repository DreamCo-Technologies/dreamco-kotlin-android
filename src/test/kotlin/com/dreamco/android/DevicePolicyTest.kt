package com.dreamco.android

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse

class DevicePolicyTest {
    private val requirements = DevicePolicyRequirements(
        minimumApiLevel = 26,
        minimumBatteryPercent = 30,
        maximumThermalStatus = 2,
        minimumMemoryMb = 2048,
        minimumStorageMb = 1024,
        requiresHighPerformance = true
    )

    @Test
    fun allowsVerifiedHealthyDeviceWithoutStartingExecution() {
        val device = DeviceSnapshot(35, 80, 1, 8192, 8192, false, false, true)
        val decision = evaluateDevicePolicy(device, requirements)
        assertEquals(LaunchDisposition.ALLOW, decision.disposition)
        assertFalse(decision.executionStarted)
    }

    @Test
    fun defersForThermalBatteryAndPowerSaveConditions() {
        val hot = DeviceSnapshot(35, 80, 4, 8192, 8192, false, false, true)
        val lowBattery = DeviceSnapshot(35, 10, 1, 8192, 8192, false, false, true)
        val powerSave = DeviceSnapshot(35, 80, 1, 8192, 8192, false, true, true)
        assertEquals(LaunchDisposition.DEFER, evaluateDevicePolicy(hot, requirements).disposition)
        assertEquals(LaunchDisposition.DEFER, evaluateDevicePolicy(lowBattery, requirements).disposition)
        assertEquals(LaunchDisposition.DEFER, evaluateDevicePolicy(powerSave, requirements).disposition)
    }

    @Test
    fun blocksUnverifiedAndInvalidDeviceSnapshots() {
        val unverified = DeviceSnapshot(35, 80, 1, 8192, 8192, false, false, false)
        val invalid = DeviceSnapshot(35, 120, 1, 8192, 8192, false, false, true)
        assertEquals(LaunchDisposition.BLOCK, evaluateDevicePolicy(unverified, requirements).disposition)
        assertEquals(LaunchDisposition.BLOCK, evaluateDevicePolicy(invalid, requirements).disposition)
    }

    @Test
    fun blocksUnsupportedApiAndInsufficientResources() {
        val oldApi = DeviceSnapshot(21, 80, 1, 8192, 8192, false, false, true)
        val lowMemory = DeviceSnapshot(35, 80, 1, 512, 8192, false, false, true)
        assertEquals(LaunchDisposition.BLOCK, evaluateDevicePolicy(oldApi, requirements).disposition)
        assertEquals(LaunchDisposition.BLOCK, evaluateDevicePolicy(lowMemory, requirements).disposition)
    }
}
