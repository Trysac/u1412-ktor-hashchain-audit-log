package io.github.trysac.ktor_hashchain_audit_log

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows

private const val APPEND_ACCEPTANCE: String =
    "POST appends an entry whose hash covers its content and the previous hash; " +
        "there is no update or delete endpoint"
private const val HASH_REASON: String = "hash does not cover the entry content"

/** Tests of [AuditLog]. */
class AuditLogTest {
    @Test
    @DisplayName(APPEND_ACCEPTANCE)
    fun appendLinksEachEntryToThePreviousHash() {
        val log = AuditLog()
        val first = log.append("first entry")
        val second = log.append("second entry")
        assertEquals(0, first.sequence)
        assertEquals(AuditHash.GENESIS_HASH, first.previousHash)
        assertEquals(1, second.sequence)
        assertEquals(first.hash, second.previousHash)
        assertEquals(AuditHash.compute(1, first.hash, "second entry"), second.hash)
        assertEquals(second.hash, log.head())
    }

    @Test
    fun exposesNoUpdateOrDeleteOperation() {
        val names =
            AuditLog::class.java.methods
                .map { it.name }
                .toSet()
        assertTrue(names.none { it in setOf("update", "delete", "remove", "set", "clear", "replace") })
    }

    @Test
    fun defaultLimitsAreApplied() {
        val log = AuditLog()
        assertEquals(10_000, log.maxEntries)
        assertEquals(4_096, log.maxPayloadBytes)
        assertEquals(0, log.size)
    }

    @Test
    fun emptyLogHasGenesisHead() {
        val log = AuditLog()
        assertEquals(AuditHash.GENESIS_HASH, log.head())
        assertEquals(emptyList<AuditEntry>(), log.entries())
        assertEquals(AuditExport(AuditHash.GENESIS_HASH, emptyList()), log.export())
        assertEquals(VerificationResult.Valid(0, AuditHash.GENESIS_HASH), log.verify())
    }

    @Test
    fun entriesReturnsASnapshot() {
        val log = AuditLog()
        log.append("one")
        val snapshot = log.entries()
        log.append("two")
        assertEquals(1, snapshot.size)
        assertEquals(2, log.size)
    }

    @Test
    fun appendRejectsWhenTheLogIsFull() {
        val log = AuditLog(maxEntries = 2)
        log.append("first")
        log.append("second")
        assertEquals("LOG_FULL", codeOf { log.append("third") })
        assertEquals(2, log.size)
        assertEquals(VerificationResult.Valid(2, log.head()), log.verify())
    }

    @Test
    fun appendEnforcesThePayloadLimitInBytes() {
        val log = AuditLog(maxPayloadBytes = 3)
        log.append("abc")
        assertEquals("INVALID_PAYLOAD", codeOf { log.append("abcd") })
        assertEquals("INVALID_PAYLOAD", codeOf { log.append("éé") })
        assertEquals(1, log.size)
    }

    @Test
    fun appendRejectsLoneSurrogatesAndAcceptsPairs() {
        val log = AuditLog()
        assertEquals("INVALID_PAYLOAD", codeOf { log.append("bad" + Char(0xD800)) })
        log.append("ok 😀")
        assertEquals(1, log.size)
    }

    @Test
    fun rejectsLimitsOutOfRange() {
        assertEquals("INVALID_CONFIG", codeOf { AuditLog(maxEntries = 0) })
        assertEquals("INVALID_CONFIG", codeOf { AuditLog(maxEntries = AuditChain.MAX_ENTRIES + 1) })
        assertEquals("INVALID_CONFIG", codeOf { AuditLog(maxPayloadBytes = 0) })
        assertEquals("INVALID_CONFIG", codeOf { AuditLog(maxPayloadBytes = AuditChain.MAX_PAYLOAD_BYTES + 1) })
    }

    @Test
    fun concurrentAppendsKeepTheChainIntact() {
        val log = AuditLog()
        val writers =
            List(4) { writer ->
                Thread { repeat(100) { log.append("writer $writer item $it") } }
            }
        writers.forEach { it.start() }
        writers.forEach { it.join() }
        assertEquals(400, log.size)
        assertEquals(VerificationResult.Valid(400, log.head()), log.verify())
    }

    @Test
    @DisplayName("Export endpoint returns the log with its head hash so a copy can be verified offline")
    fun exportCarriesHeadHashForOfflineVerification() {
        val log = AuditLog()
        listOf("alpha", "beta", "gamma").forEach { log.append(it) }
        val export = log.export()
        assertEquals(log.head(), export.headHash)
        assertEquals(3, export.entries.size)
        assertEquals(VerificationResult.Valid(3, export.headHash), export.verify())
    }

    @Test
    fun tamperedExportReportsTheFirstBrokenEntry() {
        val log = AuditLog()
        log.append("a")
        log.append("b")
        val export = log.export()
        val changed = export.entries.map { if (it.sequence == 0) it.copy(payload = "z") else it }
        assertEquals(VerificationResult.Broken(0, HASH_REASON), export.copy(entries = changed).verify())
    }

    private fun codeOf(action: () -> Unit): String = assertThrows<AuditLogException> { action() }.code
}
