package io.github.trysac.ktor_hashchain_audit_log

/** Storage of audit entries; it only appends and reads. */
public interface AuditStore {
    /** Returns a snapshot of the stored entries in storage order. */
    public fun load(): List<AuditEntry>

    /** Stores [entry] after the existing ones. */
    public fun add(entry: AuditEntry)
}

/** Volatile [AuditStore] that keeps entries in memory. */
public class InMemoryAuditStore : AuditStore {
    private val items = ArrayList<AuditEntry>()

    override fun load(): List<AuditEntry> = items.toList()

    override fun add(entry: AuditEntry) {
        items.add(entry)
    }
}
