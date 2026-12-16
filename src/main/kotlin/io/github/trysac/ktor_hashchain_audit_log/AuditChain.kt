package io.github.trysac.ktor_hashchain_audit_log

/**
 * Verification of a chain of [AuditEntry] values, read from storage or from an export.
 *
 * Verification is pure and needs no store, so a copy of a log can be checked offline. Without a pinned
 * head hash it detects a modified, deleted, reordered or inserted entry. A pinned head also detects a
 * truncated chain and a chain rewritten from scratch.
 */
public object AuditChain {
    /** Largest number of entries a chain may hold, and the largest one [verify] accepts. */
    public const val MAX_ENTRIES: Int = 100_000

    /** Largest payload size in UTF-8 bytes that a chain accepts. */
    public const val MAX_PAYLOAD_BYTES: Int = 65_536

    private const val SEQUENCE_REASON: String = "sequence number is out of order"
    private const val LINK_REASON: String = "previous hash does not match the preceding entry"
    private const val PAYLOAD_REASON: String = "payload is malformed or too large"
    private const val HASH_REASON: String = "hash does not cover the entry content"
    private const val HEAD_REASON: String = "head hash does not match the expected head"

    /**
     * Walks [entries] from the first one and reports the first broken entry.
     *
     * @param entries the chain in storage order
     * @param expectedHead head hash pinned by the verifier, or `null` to skip the head check
     * @return [VerificationResult.Valid] when every entry links and hashes correctly; otherwise
     *   [VerificationResult.Broken] for the first failing entry. When only the head check fails, the
     *   index of the result equals the number of entries.
     * @throws AuditLogException with code `TOO_MANY_ENTRIES` when [entries] has more than [MAX_ENTRIES] items
     */
    public fun verify(
        entries: List<AuditEntry>,
        expectedHead: String? = null,
    ): VerificationResult {
        if (entries.size > MAX_ENTRIES) {
            throw AuditLogException("TOO_MANY_ENTRIES", "chain has more than $MAX_ENTRIES entries")
        }
        val broken = findBreak(entries, expectedHead)
        val head = entries.lastOrNull()?.hash ?: AuditHash.GENESIS_HASH
        return broken ?: VerificationResult.Valid(entries.size, head)
    }

    /**
     * True when [payload] is well-formed UTF-16 and fits in [maxBytes] UTF-8 bytes. Every UTF-8 byte
     * count is at least the UTF-16 length, so the length check can run first.
     */
    internal fun isAcceptablePayload(
        payload: String,
        maxBytes: Int,
    ): Boolean =
        payload.length <= maxBytes &&
            isWellFormedUtf16(payload) &&
            payload.toByteArray(Charsets.UTF_8).size <= maxBytes

    private fun findBreak(
        entries: List<AuditEntry>,
        expectedHead: String?,
    ): VerificationResult.Broken? {
        var previous = AuditHash.GENESIS_HASH
        for ((index, entry) in entries.withIndex()) {
            val reason = brokenReason(index, entry, previous)
            if (reason != null) {
                return VerificationResult.Broken(index, reason)
            }
            previous = entry.hash
        }
        return if (expectedHead != null && expectedHead != previous) {
            VerificationResult.Broken(entries.size, HEAD_REASON)
        } else {
            null
        }
    }

    private fun brokenReason(
        index: Int,
        entry: AuditEntry,
        expectedPrevious: String,
    ): String? =
        when {
            entry.sequence != index -> SEQUENCE_REASON
            entry.previousHash != expectedPrevious -> LINK_REASON
            !isAcceptablePayload(entry.payload, MAX_PAYLOAD_BYTES) -> PAYLOAD_REASON
            entry.hash != AuditHash.compute(entry.sequence, entry.previousHash, entry.payload) -> HASH_REASON
            else -> null
        }

    private fun isWellFormedUtf16(text: String): Boolean {
        var index = 0
        while (index < text.length) {
            val current = text[index]
            val isPair = current.isHighSurrogate() && index + 1 < text.length && text[index + 1].isLowSurrogate()
            if (isPair) {
                index += 2
            } else if (current.isSurrogate()) {
                return false
            } else {
                index += 1
            }
        }
        return true
    }
}
