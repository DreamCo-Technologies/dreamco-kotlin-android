package com.dreamco.android
import kotlin.test.Test
import kotlin.test.assertEquals
class DevicePolicyTest {
    @Test fun permitsHealthyDevice() {
        assertEquals(LaunchDecision.Allow, DevicePolicy.evaluate(DeviceSnapshot(34, 90, 0)))
    }
    @Test fun defersLowBattery() {
        assertEquals(LaunchDecision.Defer("battery below safe threshold"), DevicePolicy.evaluate(DeviceSnapshot(34, 10, 0)))
    }
    @Test fun defersCriticalThermalState() {
        assertEquals(LaunchDecision.Defer("device thermal status is critical"), DevicePolicy.evaluate(DeviceSnapshot(34, 80, 4)))
    }
}
