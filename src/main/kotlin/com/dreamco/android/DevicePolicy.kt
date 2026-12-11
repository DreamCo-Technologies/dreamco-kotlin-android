package com.dreamco.android

enum class LaunchDisposition { ALLOW, DEFER, BLOCK }

data class DeviceSnapshot(
    val apiLevel: Int,
    val batteryPercent: Int,
    val thermalStatus: Int,
    val availableMemoryMb: Long,
    val availableStorageMb: Long,
    val isCharging: Boolean,
    val powerSaveMode: Boolean,
    val verified: Boolean
)

data class DevicePolicyRequirements(
    val minimumApiLevel: Int,
    val minimumBatteryPercent: Int,
    val maximumThermalStatus: Int,
    val minimumMemoryMb: Long,
    val minimumStorageMb: Long,
    val requiresHighPerformance: Boolean = false
)

data class DevicePolicyDecision(
    val disposition: LaunchDisposition,
    val reason: String,
    val executionStarted: Boolean = false,
    val requiresHumanApproval: Boolean = true
)

fun evaluateDevicePolicy(
    device: DeviceSnapshot,
    requirements: DevicePolicyRequirements
): DevicePolicyDecision {
    if (!device.verified) {
        return DevicePolicyDecision(LaunchDisposition.BLOCK, "Device snapshot is not verified")
    }
    if (device.apiLevel < 1 ||
        device.batteryPercent !in 0..100 ||
        device.thermalStatus !in 0..6 ||
        device.availableMemoryMb < 0 ||
        device.availableStorageMb < 0
    ) {
        return DevicePolicyDecision(LaunchDisposition.BLOCK, "Device snapshot contains invalid values")
    }
    if (requirements.minimumApiLevel < 1 ||
        requirements.minimumBatteryPercent !in 0..100 ||
        requirements.maximumThermalStatus !in 0..6 ||
        requirements.minimumMemoryMb < 0 ||
        requirements.minimumStorageMb < 0
    ) {
        return DevicePolicyDecision(LaunchDisposition.BLOCK, "Device policy requirements are invalid")
    }
    if (device.apiLevel < requirements.minimumApiLevel) {
        return DevicePolicyDecision(LaunchDisposition.BLOCK, "Android API level is below policy minimum")
    }
    if (device.availableMemoryMb < requirements.minimumMemoryMb ||
        device.availableStorageMb < requirements.minimumStorageMb
    ) {
        return DevicePolicyDecision(LaunchDisposition.BLOCK, "Available resources are below policy minimum")
    }
    if (device.thermalStatus > requirements.maximumThermalStatus) {
        return DevicePolicyDecision(LaunchDisposition.DEFER, "Thermal state requires cooling before launch")
    }
    if (device.batteryPercent < requirements.minimumBatteryPercent && !device.isCharging) {
        return DevicePolicyDecision(LaunchDisposition.DEFER, "Battery level is below policy minimum")
    }
    if (requirements.requiresHighPerformance && device.powerSaveMode) {
        return DevicePolicyDecision(LaunchDisposition.DEFER, "Power-save mode prevents high-performance work")
    }
    return DevicePolicyDecision(LaunchDisposition.ALLOW, "Device meets declared policy requirements")
}
