package com.dreamco.buddy

import java.nio.charset.StandardCharsets
import java.security.MessageDigest
import java.time.Duration
import java.time.Instant
import java.time.OffsetDateTime
import javax.crypto.Mac
import javax.crypto.spec.SecretKeySpec

data class BuddyEnvelope(
    val schema: String = "dreamco.buddy_envelope.v1",
    val taskId: String,
    val targetRepository: String,
    val objective: String,
    val issuedAt: String,
    val inputs: Map<String, String> = emptyMap(),
    val signatureHex: String = ""
)

object BuddyEnvelopeSigner {
    private const val MIN_KEY_BYTES = 32
    private const val MAX_TASK_ID_LENGTH = 128
    private const val MAX_OBJECTIVE_LENGTH = 8000
    private const val MAX_INPUT_FIELDS = 64
    private const val MAX_INPUT_KEY_LENGTH = 128
    private const val MAX_INPUT_VALUE_LENGTH = 2048
    private val maximumAge = Duration.ofMinutes(15)
    private val futureSkew = Duration.ofMinutes(5)

    private fun escape(value: String): String = buildString {
        append('"')
        value.forEach { ch ->
            when (ch) {
                '\\' -> append("\\\\")
                '"' -> append("\\\"")
                '\n' -> append("\\n")
                '\r' -> append("\\r")
                '\t' -> append("\\t")
                else -> if (ch.code < 0x20) append("\\u%04x".format(ch.code)) else append(ch)
            }
        }
        append('"')
    }

    fun canonicalPayload(envelope: BuddyEnvelope): ByteArray {
        val inputParts = envelope.inputs.toSortedMap().map { entry ->
            escape(entry.key) + ":" + escape(entry.value)
        }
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

    private fun validateEnvelope(envelope: BuddyEnvelope, key: ByteArray): Boolean {
        return key.size >= MIN_KEY_BYTES &&
            envelope.schema == "dreamco.buddy_envelope.v1" &&
            envelope.taskId.isNotBlank() &&
            envelope.taskId.length <= MAX_TASK_ID_LENGTH &&
            envelope.targetRepository.isNotBlank() &&
            envelope.objective.isNotBlank() &&
            envelope.objective.length <= MAX_OBJECTIVE_LENGTH &&
            envelope.inputs.size <= MAX_INPUT_FIELDS &&
            envelope.inputs.all { (name, value) ->
                name.isNotBlank() && name.length <= MAX_INPUT_KEY_LENGTH &&
                    value.length <= MAX_INPUT_VALUE_LENGTH
            }
    }

    fun sign(envelope: BuddyEnvelope, key: ByteArray): String {
        require(validateEnvelope(envelope, key)) { "invalid Buddy envelope or HMAC key" }
        val mac = Mac.getInstance("HmacSHA256")
        mac.init(SecretKeySpec(key, "HmacSHA256"))
        return mac.doFinal(canonicalPayload(envelope)).joinToString("") {
            "%02x".format(it.toInt() and 0xff)
        }
    }

    fun verify(
        envelope: BuddyEnvelope,
        key: ByteArray,
        expectedRepository: String,
        now: Instant = Instant.now()
    ): Boolean {
        if (!validateEnvelope(envelope, key) ||
            expectedRepository.isBlank() ||
            envelope.targetRepository != expectedRepository ||
            envelope.signatureHex.length != 64 ||
            !envelope.signatureHex.all { it in "0123456789abcdefABCDEF" }
        ) return false

        val issuedAt = try {
            OffsetDateTime.parse(envelope.issuedAt).toInstant()
        } catch (_: Exception) {
            return false
        }
        val age = Duration.between(issuedAt, now)
        if (age > maximumAge || age < futureSkew.negated()) return false

        return try {
            val expected = sign(envelope, key).toByteArray(StandardCharsets.US_ASCII)
            val actual = envelope.signatureHex.lowercase().toByteArray(StandardCharsets.US_ASCII)
            MessageDigest.isEqual(expected, actual)
        } catch (_: Exception) {
            false
        }
    }
}

data class AndroidDeviceProfile(
    val sdkInt: Int,
    val availableMemoryMb: Long,
    val availableStorageMb: Long,
    val verified: Boolean
)

data class AndroidModelRequirements(
    val minimumSdk: Int,
    val minimumMemoryMb: Long,
    val minimumStorageMb: Long
)

data class AndroidPreflight(
    val status: String,
    val reason: String,
    val executionStarted: Boolean = false,
    val requiresHumanApproval: Boolean = true
)

fun preflightAndroid(device: AndroidDeviceProfile, model: AndroidModelRequirements): AndroidPreflight {
    if (!device.verified) {
        return AndroidPreflight("BLOCKED_UNVERIFIED_DEVICE", "Device profile is not verified")
    }
    if (device.sdkInt < 1 || device.availableMemoryMb < 0 || device.availableStorageMb < 0) {
        return AndroidPreflight("BLOCKED_INVALID_DEVICE_PROFILE", "Device resource profile is invalid")
    }
    if (model.minimumSdk < 1 || model.minimumMemoryMb < 0 || model.minimumStorageMb < 0) {
        return AndroidPreflight("BLOCKED_INVALID_MODEL_REQUIREMENTS", "Model requirements are invalid")
    }
    if (device.sdkInt < model.minimumSdk) {
        return AndroidPreflight("BLOCKED_SDK", "Android API level is below the model requirement")
    }
    if (device.availableMemoryMb < model.minimumMemoryMb) {
        return AndroidPreflight("BLOCKED_MEMORY", "Available memory is insufficient")
    }
    if (device.availableStorageMb < model.minimumStorageMb) {
        return AndroidPreflight("BLOCKED_STORAGE", "Available storage is insufficient")
    }
    return AndroidPreflight("READY_FOR_APPROVAL", "Verified Android device meets declared requirements")
}
