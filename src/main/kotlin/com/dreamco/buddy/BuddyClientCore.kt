package com.dreamco.buddy

import java.nio.charset.StandardCharsets
import java.security.MessageDigest
import javax.crypto.Mac
import javax.crypto.spec.SecretKeySpec

data class BuddyEnvelope(val schema: String = "dreamco.buddy_envelope.v1", val taskId: String, val targetRepository: String, val objective: String, val issuedAt: String, val inputs: Map<String, String> = emptyMap(), val signatureHex: String = "")

object BuddyEnvelopeSigner {
    private fun escape(value: String): String = buildString {
        append('"')
        value.forEach { ch -> when (ch) {
            '\\' -> append("\\\\")
            '"' -> append("\\\"")
            '\n' -> append("\\n")
            '\r' -> append("\\r")
            '\t' -> append("\\t")
            else -> if (ch.code < 0x20) append("\\u%04x".format(ch.code)) else append(ch)
        } }
        append('"')
    }
    fun canonicalPayload(envelope: BuddyEnvelope): ByteArray {
        val inputParts = envelope.inputs.toSortedMap().map { entry -> escape(entry.key) + ":" + escape(entry.value) }
        val fields = listOf(
            "\"inputs\":{" + inputParts.joinToString(",") + "}",
            "\"issued_at\":" + escape(envelope.issuedAt),
            "\"objective\":" + escape(envelope.objective),
            "\"schema\":" + escape(envelope.schema),
            "\"target_repository\":" + escape(envelope.targetRepository),
            "\"task_id\":" + escape(envelope.taskId)
        )
        return ("{" + fields.joinToString(",") + "}").toByteArray(StandardCharsets.UTF_8)
    }

    fun sign(envelope: BuddyEnvelope, key: ByteArray): String {
        require(key.isNotEmpty()) { "HMAC key is required" }
        val mac = Mac.getInstance("HmacSHA256")
        mac.init(SecretKeySpec(key, "HmacSHA256"))
        return mac.doFinal(canonicalPayload(envelope)).joinToString("") { "%02x".format(it.toInt() and 0xff) }
    }
    fun verify(envelope: BuddyEnvelope, key: ByteArray, expectedRepository: String): Boolean {
        if (key.isEmpty() || envelope.schema != "dreamco.buddy_envelope.v1" || envelope.targetRepository != expectedRepository || envelope.taskId.isBlank() || envelope.objective.isBlank() || envelope.objective.length > 8000) return false
        return try {
            val expected = sign(envelope, key).toByteArray(StandardCharsets.US_ASCII)
            val actual = envelope.signatureHex.lowercase().toByteArray(StandardCharsets.US_ASCII)
            MessageDigest.isEqual(expected, actual)
        } catch (_: Exception) { false }
    }
}

data class AndroidDeviceProfile(val sdkInt: Int, val availableMemoryMb: Long, val availableStorageMb: Long, val verified: Boolean)
data class AndroidModelRequirements(val minimumSdk: Int, val minimumMemoryMb: Long, val minimumStorageMb: Long)
data class AndroidPreflight(val status: String, val reason: String, val executionStarted: Boolean = false, val requiresHumanApproval: Boolean = true)
fun preflightAndroid(device: AndroidDeviceProfile, model: AndroidModelRequirements): AndroidPreflight {
    if (!device.verified) return AndroidPreflight("BLOCKED_UNVERIFIED_DEVICE", "Device profile is not verified")
    if (device.sdkInt < model.minimumSdk) return AndroidPreflight("BLOCKED_SDK", "Android API level is below the model requirement")
    if (device.availableMemoryMb < model.minimumMemoryMb) return AndroidPreflight("BLOCKED_MEMORY", "Available memory is insufficient")
    if (device.availableStorageMb < model.minimumStorageMb) return AndroidPreflight("BLOCKED_STORAGE", "Available storage is insufficient")
    return AndroidPreflight("READY_FOR_APPROVAL", "Verified Android device meets declared requirements")
}
