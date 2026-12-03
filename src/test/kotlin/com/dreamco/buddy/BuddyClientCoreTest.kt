package com.dreamco.buddy
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
class BuddyClientCoreTest {
    @Test fun envelopeIsSignedAndRepositoryBound() {
        val envelope = BuddyEnvelope(taskId="t1", targetRepository="DreamCo-Technologies/dreamco-kotlin-android", objective="preflight", issuedAt="2026-12-03T00:00:00Z")
        val signed = envelope.copy(signatureHex=BuddyEnvelopeSigner.sign(envelope, "test-key".toByteArray()))
        assertEquals("95b06f6edade68fc2eea73ab2dc09b2b765b302f43fb4ac067f40a91d56c471c", signed.signatureHex)
        assertTrue(BuddyEnvelopeSigner.verify(signed, "test-key".toByteArray(), "DreamCo-Technologies/dreamco-kotlin-android"))
        assertFalse(BuddyEnvelopeSigner.verify(signed, "wrong".toByteArray(), "DreamCo-Technologies/dreamco-kotlin-android"))
    }
    @Test fun preflightBlocksUnverifiedAndInsufficientDevices() {
        val model=AndroidModelRequirements(26,4096,2048)
        assertEquals("BLOCKED_UNVERIFIED_DEVICE",preflightAndroid(AndroidDeviceProfile(35,8192,8192,false),model).status)
        assertEquals("BLOCKED_MEMORY",preflightAndroid(AndroidDeviceProfile(35,1024,8192,true),model).status)
        assertEquals("READY_FOR_APPROVAL",preflightAndroid(AndroidDeviceProfile(35,8192,8192,true),model).status)
    }
}
