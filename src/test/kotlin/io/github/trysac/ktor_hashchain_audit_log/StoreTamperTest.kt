package io.github.trysac.ktor_hashchain_audit_log

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

/** Store that lets a test edit entries directly, bypassing the log. */
private class TamperableStore : AuditStore {
    val items = ArrayList<AuditEntry>()

    override fun load(): List<AuditEntry> = items.toList()

    override fun add(entry: AuditEntry) {
        items.add(entry)
    }
}

/** Tests of tampering directly in storage. */
class StoreTamperTest {
    private fun filled(): Pair<AuditLog, TamperableStore> {
        val store = TamperableStore()
        val log = AuditLog(store = store)
        listOf("a", "b", "c", "d").forEach { log.append(it) }
        return log to store
    }

    @Test
    fun modifyInStorageIsDetected() {
        val (log, store) = filled()
        store.items[1] = store.items[1].copy(payload = "x")
        assertEquals(1, (log.verify() as VerificationResult.Broken).index)
    }

    @Test
    fun deleteInStorageIsDetected() {
        val (log, store) = filled()
        store.items.removeAt(1)
        assertEquals(1, (log.verify() as VerificationResult.Broken).index)
    }

    @Test
    fun reorderInStorageIsDetected() {
        val (log, store) = filled()
        val moved = store.items.removeAt(1)
        store.items.add(2, moved)
        assertEquals(1, (log.verify() as VerificationResult.Broken).index)
    }

    @Test
    fun insertInStorageIsDetected() {
        val (log, store) = filled()
        store.items.add(2, store.items[1])
        assertEquals(2, (log.verify() as VerificationResult.Broken).index)
    }
}
