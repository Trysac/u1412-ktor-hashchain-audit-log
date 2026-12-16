package io.github.trysac.ktor_hashchain_audit_log

import net.jqwik.api.ForAll
import net.jqwik.api.Property
import net.jqwik.api.constraints.IntRange
import net.jqwik.api.constraints.StringLength
import org.junit.jupiter.api.Assertions.assertEquals

private const val SEQUENCE_REASON: String = "sequence number is out of order"
private const val HEAD_REASON: String = "head hash does not match the expected head"

private fun honestLog(count: Int): AuditLog {
    val log = AuditLog()
    for (number in 0 until count) {
        log.append("entry $number")
    }
    return log
}

/** Property tests of the chain invariants. */
class AuditPropertiesTest {
    @Property
    fun honestChainsVerify(
        @ForAll @IntRange(min = 0, max = 20) count: Int,
    ) {
        val log = honestLog(count)
        assertEquals(VerificationResult.Valid(count, log.head()), log.verify())
    }

    @Property
    fun anyModifiedPayloadIsDetectedAtItsIndex(
        @ForAll @IntRange(min = 1, max = 8) count: Int,
        @ForAll @IntRange(min = 0, max = 7) position: Int,
        @ForAll @StringLength(max = 20) suffix: String,
    ) {
        val chain = honestLog(count).entries().toMutableList()
        val index = position % count
        chain[index] = chain[index].copy(payload = chain[index].payload + "~" + suffix)
        val result = AuditChain.verify(chain)
        assertEquals(index, (result as VerificationResult.Broken).index)
    }

    @Property
    fun anyDeletionBeforeTheTailIsDetected(
        @ForAll @IntRange(min = 2, max = 8) count: Int,
        @ForAll @IntRange(min = 0, max = 6) position: Int,
    ) {
        val chain = honestLog(count).entries().toMutableList()
        val index = position % (count - 1)
        chain.removeAt(index)
        assertEquals(VerificationResult.Broken(index, SEQUENCE_REASON), AuditChain.verify(chain))
    }

    @Property
    fun truncatedChainFailsAgainstPinnedHead(
        @ForAll @IntRange(min = 1, max = 8) count: Int,
    ) {
        val log = honestLog(count)
        val truncated = log.entries().dropLast(1)
        assertEquals(VerificationResult.Broken(count - 1, HEAD_REASON), AuditChain.verify(truncated, log.head()))
    }
}
