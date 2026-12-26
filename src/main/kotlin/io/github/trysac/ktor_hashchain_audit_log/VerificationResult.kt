package io.github.trysac.ktor_hashchain_audit_log

/** Outcome of verifying an audit chain. */
public sealed interface VerificationResult {
    /**
     * The whole chain is intact.
     *
     * @property entryCount number of verified entries
     * @property headHash hash of the last entry, or the genesis hash for an empty chain
     */
    public data class Valid(
        public val entryCount: Int,
        public val headHash: String,
    ) : VerificationResult

    /**
     * The chain is broken.
     *
     * @property index zero-based index of the first broken entry; equal to the number of entries when
     *   only the expected head does not match
     * @property reason fixed, human-readable reason that contains no input data
     */
    public data class Broken(
        public val index: Int,
        public val reason: String,
    ) : VerificationResult
}
