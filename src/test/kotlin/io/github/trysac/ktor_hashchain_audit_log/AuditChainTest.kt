package io.github.trysac.ktor_hashchain_audit_log

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows

private const val TAMPER_ACCEPTANCE: String =
    "Tests that modify, delete, reorder or insert an entry directly in storage are all detected by verification"
private const val HASH_REASON: String = "hash does not cover the entry content"
private const val LINK_REASON: String = "previous hash does not match the preceding entry"
private const val SEQUENCE_REASON: String = "sequence number is out of order"
private const val PAYLOAD_REASON: String = "payload is malformed or too large"
private const val HEAD_REASON: String = "head hash does not match the expected head"
private val samplePayloads: List<String> = listOf("open account", "deposit 100", "withdraw 40", "close account")

/** Tests of [AuditChain] verification against tampering. */
class AuditChainTest {
    private fun rebuild(payloads: List<String>): List<AuditEntry> {
        var previous = AuditHash.GENESIS_HASH
        return payloads.mapIndexed { index, payload ->
            val entry = AuditEntry(index, payload, previous, AuditHash.compute(index, previous, payload))
            previous = entry.hash
            entry
        }
    }

    private fun sample(): List<AuditEntry> = rebuild(samplePayloads)

    @Test
    @DisplayName(TAMPER_ACCEPTANCE)
    fun modifiedEntryIsDetected() {
        val entries = sample().toMutableList()
        entries[1] = entries[1].copy(payload = "deposit 900")
        assertEquals(VerificationResult.Broken(1, HASH_REASON), AuditChain.verify(entries))
    }

    @Test
    fun modifiedEntryWithRecomputedHashBreaksTheNextLink() {
        val entries = sample().toMutableList()
        val forged = entries[1].copy(payload = "deposit 900")
        entries[1] = forged.copy(hash = AuditHash.compute(1, forged.previousHash, forged.payload))
        assertEquals(VerificationResult.Broken(2, LINK_REASON), AuditChain.verify(entries))
    }

    @Test
    fun deletedMiddleEntryIsDetected() {
        val entries = sample().toMutableList()
        entries.removeAt(1)
        assertEquals(VerificationResult.Broken(1, SEQUENCE_REASON), AuditChain.verify(entries))
    }

    @Test
    fun deletedFirstEntryIsDetected() {
        assertEquals(VerificationResult.Broken(0, SEQUENCE_REASON), AuditChain.verify(sample().drop(1)))
    }

    @Test
    fun reorderedEntriesAreDetected() {
        val base = sample()
        val swapped = listOf(base[0], base[2], base[1], base[3])
        assertEquals(VerificationResult.Broken(1, SEQUENCE_REASON), AuditChain.verify(swapped))
    }

    @Test
    fun insertedEntryIsDetected() {
        val base = sample()
        val inserted = base.take(2) + base[1] + base.drop(2)
        assertEquals(VerificationResult.Broken(2, SEQUENCE_REASON), AuditChain.verify(inserted))
    }

    @Test
    fun wholeChainRewrittenIsDetectedOnlyWithPinnedHead() {
        val head = sample().last().hash
        val rewritten = rebuild(listOf("open account", "deposit 100", "forged entry", "withdraw 40", "close account"))
        assertEquals(VerificationResult.Valid(5, rewritten.last().hash), AuditChain.verify(rewritten))
        assertEquals(VerificationResult.Broken(5, HEAD_REASON), AuditChain.verify(rewritten, head))
    }

    @Test
    fun truncationIsDetectedWithPinnedHead() {
        val original = sample()
        val truncated = original.dropLast(1)
        assertEquals(VerificationResult.Valid(3, original[2].hash), AuditChain.verify(truncated))
        assertEquals(VerificationResult.Broken(3, HEAD_REASON), AuditChain.verify(truncated, original.last().hash))
    }

    @Test
    fun recomputedLastEntryIsDetectedWithPinnedHead() {
        val original = sample()
        val last = original.last().copy(payload = "close account twice")
        val rehashed = last.copy(hash = AuditHash.compute(last.sequence, last.previousHash, last.payload))
        val forged = original.dropLast(1) + rehashed
        assertEquals(VerificationResult.Valid(4, forged.last().hash), AuditChain.verify(forged))
        assertEquals(VerificationResult.Broken(4, HEAD_REASON), AuditChain.verify(forged, original.last().hash))
    }

    @Test
    fun intactChainVerifiesWithItsHead() {
        val entries = sample()
        assertEquals(VerificationResult.Valid(4, entries.last().hash), AuditChain.verify(entries, entries.last().hash))
    }

    @Test
    fun emptyChainVerifies() {
        assertEquals(VerificationResult.Valid(0, AuditHash.GENESIS_HASH), AuditChain.verify(emptyList()))
        assertEquals(VerificationResult.Broken(0, HEAD_REASON), AuditChain.verify(emptyList(), "a".repeat(64)))
    }

    @Test
    fun wrongPreviousHashOfFirstEntryIsDetected() {
        val previous = "1".repeat(64)
        val entry = AuditEntry(0, "open account", previous, AuditHash.compute(0, previous, "open account"))
        assertEquals(VerificationResult.Broken(0, LINK_REASON), AuditChain.verify(listOf(entry)))
    }

    @Test
    fun malformedOrOversizedPayloadIsReported() {
        val malformed = AuditEntry(0, "bad" + Char(0xD800), AuditHash.GENESIS_HASH, "x")
        val oversized = AuditEntry(0, "a".repeat(AuditChain.MAX_PAYLOAD_BYTES + 1), AuditHash.GENESIS_HASH, "x")
        assertEquals(VerificationResult.Broken(0, PAYLOAD_REASON), AuditChain.verify(listOf(malformed)))
        assertEquals(VerificationResult.Broken(0, PAYLOAD_REASON), AuditChain.verify(listOf(oversized)))
    }

    @Test
    fun verificationRejectsChainsAboveTheEntryLimit() {
        val entries = List(AuditChain.MAX_ENTRIES + 1) { AuditEntry(it, "", AuditHash.GENESIS_HASH, "x") }
        val error = assertThrows<AuditLogException> { AuditChain.verify(entries) }
        assertEquals("TOO_MANY_ENTRIES", error.code)
    }

    @Test
    fun payloadAcceptanceCoversSurrogatesAndByteLimit() {
        assertTrue(AuditChain.isAcceptablePayload("a😀", 10))
        assertTrue(AuditChain.isAcceptablePayload("é", 2))
        assertFalse(AuditChain.isAcceptablePayload(Char(0xDE00) + "a", 10))
        assertFalse(AuditChain.isAcceptablePayload("a" + Char(0xD83D), 10))
        assertFalse(AuditChain.isAcceptablePayload(Char(0xD83D) + "a", 10))
        assertFalse(AuditChain.isAcceptablePayload("abcde", 4))
        assertFalse(AuditChain.isAcceptablePayload("😀", 3))
    }
}
