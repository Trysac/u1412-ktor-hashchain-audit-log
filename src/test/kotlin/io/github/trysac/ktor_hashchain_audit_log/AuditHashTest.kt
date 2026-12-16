package io.github.trysac.ktor_hashchain_audit_log

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNotEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows

/** Tests of [AuditHash]. */
class AuditHashTest {
    @Test
    fun sha256MatchesStandardVectors() {
        assertEquals(
            "e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855",
            AuditHash.sha256Hex(""),
        )
        assertEquals(
            "ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad",
            AuditHash.sha256Hex("abc"),
        )
    }

    @Test
    fun genesisHashIsSixtyFourZeros() {
        assertEquals("0".repeat(64), AuditHash.GENESIS_HASH)
    }

    @Test
    fun computeCoversSequencePreviousHashAndPayload() {
        val base = AuditHash.compute(0, AuditHash.GENESIS_HASH, "payload")
        assertEquals(64, base.length)
        assertTrue(base.all { it in '0'..'9' || it in 'a'..'f' })
        assertEquals(base, AuditHash.compute(0, AuditHash.GENESIS_HASH, "payload"))
        assertNotEquals(base, AuditHash.compute(1, AuditHash.GENESIS_HASH, "payload"))
        assertNotEquals(base, AuditHash.compute(0, "1".repeat(64), "payload"))
        assertNotEquals(base, AuditHash.compute(0, AuditHash.GENESIS_HASH, "payload "))
    }

    @Test
    fun computeSeparatesPayloadsWithEmbeddedLineBreaks() {
        val injected = AuditHash.compute(0, AuditHash.GENESIS_HASH, "x\n1\ny")
        val plain = AuditHash.compute(0, AuditHash.GENESIS_HASH, "x")
        assertNotEquals(injected, plain)
    }

    @Test
    fun computeRejectsMalformedOrOversizedPayload() {
        val malformed =
            assertThrows<AuditLogException> {
                AuditHash.compute(0, AuditHash.GENESIS_HASH, "bad" + Char(0xDC00))
            }
        assertEquals("INVALID_PAYLOAD", malformed.code)
        val oversized =
            assertThrows<AuditLogException> {
                AuditHash.compute(0, AuditHash.GENESIS_HASH, "a".repeat(AuditChain.MAX_PAYLOAD_BYTES + 1))
            }
        assertEquals("INVALID_PAYLOAD", oversized.code)
    }
}
