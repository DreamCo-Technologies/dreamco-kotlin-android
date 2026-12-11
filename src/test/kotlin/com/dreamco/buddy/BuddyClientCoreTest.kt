package com.dreamco.buddy

import java.time.Instant
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class BuddyClientCoreTest {
    private val key = "0123456789abcdef0123456789abcdef".toByteArray()

    @Test
    fun envelopeIsSignedAndRepositoryBound() {
        val now = Instant.parse("2026-12-11T12:00:00Z")
        val envelope = BuddyEnvelope(
            taskId = "t1",
            targetRepository = "DreamCo-Technologies/dreamco-kotlin-android",
            objective = "preflight",
            issuedAt = now.toString()
        )
        val signed = envelope.copy(signatureHex = BuddyEnvelopeSigner.sign(envelope, key))
        assertTrue(BuddyEnvelopeSigner.verify(signed, key, envelope.targetRepository, now))
        assertFalse(BuddyEnvelopeSigner.verify(signed, key, "DreamCo-Technologies/other", now))
        assertFalse(BuddyEnvelopeSigner.verify(signed, "wrong".toByteArray(), envelope.targetRepository, now))
    }

    @Test
    fun envelopeFreshnessAndKeyStrengthAreEnforced() {
        val now = Instant.parse("2026-12-11T12:00:00Z")
        val envelope = BuddyEnvelope(
            taskId = "t2",
            targetRepository = "DreamCo-Technologies/dreamco-kotlin-android",
            objective = "preflight",
            issuedAt = now.toString()
        )
        val signed = envelope.copy(signatureHex = BuddyEnvelopeSigner.sign(envelope, key))
        assertFalse(BuddyEnvelopeSigner.verify(signed, key, envelope.targetRepository, now.plusSeconds(901)))
        assertFalse(BuddyEnvelopeSigner.verify(signed, key, envelope.targetRepository, now.minusSeconds(301)))
        assertFalse(BuddyEnvelopeSigner.verify(signed, "short".toByteArray(), envelope.targetRepository, now))
    }

    @Test
    fun preflightBlocksUnverifiedAndInsufficientDevices() {
        val model = AndroidModelRequirements(26, 4096, 2048)
        assertEquals(
            "BLOCKED_UNVERIFIED_DEVICE",
            preflightAndroid(AndroidDeviceProfile(35, 8192, 8192, false), model).status
        )
        assertEquals(
            "BLOCKED_MEMORY",
            preflightAndroid(AndroidDeviceProfile(35, 1024, 8192, true), model).status
        )
        assertEquals(
            "READY_FOR_APPROVAL",
            preflightAndroid(AndroidDeviceProfile(35, 8192, 8192, true), model).status
        )
        assertFalse(preflightAndroid(AndroidDeviceProfile(35, 8192, 8192, true), model).executionStarted)
    }
}
