package io.github.trysac.ktor_hashchain_audit_log

/**
 * One immutable entry of an audit chain.
 *
 * @property sequence zero-based position of the entry in the chain
 * @property payload the recorded text, well-formed UTF-16 and within the payload limit
 * @property previousHash hash of the preceding entry, or [AuditHash.GENESIS_HASH] for the first entry
 * @property hash SHA-256 over the sequence, the previous hash and the payload, in lower-case hex
 */
public data class AuditEntry(
    public val sequence: Int,
    public val payload: String,
    public val previousHash: String,
    public val hash: String,
)
