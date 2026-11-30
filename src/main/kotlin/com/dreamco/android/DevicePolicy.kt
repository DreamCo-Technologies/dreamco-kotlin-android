package com.dreamco.android

data class DeviceSnapshot(val apiLevel: Int, val batteryPercent: Int, val thermalStatus: Int)
sealed class LaunchDecision {
    data object Allow : LaunchDecision()
    data class Defer(val reason: String) : LaunchDecision()
}
object DevicePolicy {
    fun evaluate(device: DeviceSnapshot, minimumApi: Int = 26): LaunchDecision {
        if (device.apiLevel < minimumApi) return LaunchDecision.Defer("unsupported Android API level")
        if (device.batteryPercent !in 0..100) return LaunchDecision.Defer("invalid battery reading")
        if (device.batteryPercent < 20) return LaunchDecision.Defer("battery below safe threshold")
        if (device.thermalStatus >= 4) return LaunchDecision.Defer("device thermal status is critical")
        return LaunchDecision.Allow
    }
}
