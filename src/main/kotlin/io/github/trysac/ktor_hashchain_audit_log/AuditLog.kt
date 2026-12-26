package io.github.trysac.ktor_hashchain_audit_log

/**
 * Append-only, in-memory audit log whose entries form a SHA-256 hash chain.
 *
 * The public API has no update or delete operation: entries are only added at the end. When the log
 * holds [maxEntries] entries, [append] fails with code `LOG_FULL` instead of evicting an entry, since
 * eviction would break the chain. Every method is safe to call from several threads.
 *
 * @property maxEntries largest number of entries the log accepts, between 1 and [AuditChain.MAX_ENTRIES]
 * @property maxPayloadBytes largest payload in UTF-8 bytes, between 1 and [AuditChain.MAX_PAYLOAD_BYTES]
 * @throws AuditLogException with code `INVALID_CONFIG` when a limit is out of range
 */
public class AuditLog(
    public val maxEntries: Int = DEFAULT_MAX_ENTRIES,
    public val maxPayloadBytes: Int = DEFAULT_MAX_PAYLOAD_BYTES,
    private val store: AuditStore = InMemoryAuditStore(),
) {
    private val lock = Any()
    private val log: AuditStore get() = store

    init {
        requireInRange("maxEntries", maxEntries, AuditChain.MAX_ENTRIES)
        requireInRange("maxPayloadBytes", maxPayloadBytes, AuditChain.MAX_PAYLOAD_BYTES)
    }

    /** Number of entries currently in the log. */
    public val size: Int
        get() = synchronized(lock) { log.load().size }

    /**
     * Appends [payload] as the next entry. The entry hash covers its sequence number, the hash of the
     * previous entry and the payload.
     *
     * @return the stored entry
     * @throws AuditLogException with code `LOG_FULL` when the log holds [maxEntries] entries, or with
     *   code `INVALID_PAYLOAD` when the payload is malformed UTF-16 or exceeds [maxPayloadBytes]
     */
    public fun append(payload: String): AuditEntry =
        synchronized(lock) {
            val stored = log.load()
            if (stored.size >= maxEntries) {
                throw AuditLogException("LOG_FULL", "audit log reached its limit of $maxEntries entries")
            }
            if (!AuditChain.isAcceptablePayload(payload, maxPayloadBytes)) {
                val message = "payload is malformed or exceeds $maxPayloadBytes bytes"
                throw AuditLogException("INVALID_PAYLOAD", message)
            }
            val previous = stored.lastOrNull()?.hash ?: AuditHash.GENESIS_HASH
            val sequence = stored.size
            val hash = AuditHash.compute(sequence, previous, payload)
            val entry = AuditEntry(sequence, payload, previous, hash)
            log.add(entry)
            entry
        }

    /** Returns the entries in chain order; the returned list does not change when the log grows. */
    public fun entries(): List<AuditEntry> = synchronized(lock) { log.load() }

    /** Hash of the last entry, or [AuditHash.GENESIS_HASH] for an empty log. */
    public fun head(): String = synchronized(lock) { headHash() }

    /** Exports the entries together with their head hash, read in one atomic step. */
    public fun export(): AuditExport = synchronized(lock) { AuditExport(headHash(), log.load()) }

    /** Verifies the entries of this log against its head hash. */
    public fun verify(): VerificationResult = export().verify()

    private fun headHash(): String = log.load().lastOrNull()?.hash ?: AuditHash.GENESIS_HASH

    /** Limits of an [AuditLog]. */
    public companion object {
        /** Default limit on the number of entries. */
        public const val DEFAULT_MAX_ENTRIES: Int = 10_000

        /** Default limit on the payload size in UTF-8 bytes. */
        public const val DEFAULT_MAX_PAYLOAD_BYTES: Int = 4_096

        private fun requireInRange(
            name: String,
            value: Int,
            upper: Int,
        ) {
            if (value !in 1..upper) {
                throw AuditLogException("INVALID_CONFIG", "$name must be between 1 and $upper")
            }
        }
    }
}
