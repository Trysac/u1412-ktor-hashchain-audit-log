package io.github.trysac.ktor_hashchain_audit_log

/**
 * Export of a whole log: its entries and head hash, enough to verify a copy offline.
 *
 * @property headHash hash of the last entry, or the genesis hash for an empty log
 * @property entries the entries in chain order
 */
public data class AuditExport(
    public val headHash: String,
    public val entries: List<AuditEntry>,
) {
    /** Verifies the exported entries against the exported head hash. */
    public fun verify(): VerificationResult = AuditChain.verify(entries, headHash)
}
