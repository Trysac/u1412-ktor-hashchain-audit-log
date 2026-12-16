package io.github.trysac.ktor_hashchain_audit_log

import java.security.MessageDigest

/**
 * Hash function of the audit chain.
 *
 * An entry hash is the SHA-256 digest, in lower-case hex, of a versioned and length-prefixed encoding
 * of the sequence number, the previous hash and the UTF-8 payload. The length prefixes make the
 * encoding unambiguous, so two different entries never share an encoding.
 */
public object AuditHash {
    /** Previous-hash value of the first entry: 64 zero characters. */
    public val GENESIS_HASH: String = "0".repeat(HASH_LENGTH)

    private const val HASH_LENGTH: Int = 64
    private const val DOMAIN: String = "ktor-hashchain-audit-log/v1"
    private const val HEX_DIGITS: String = "0123456789abcdef"
    private const val BYTE_MASK: Int = 0xFF
    private const val NIBBLE_MASK: Int = 0x0F
    private const val NIBBLE_BITS: Int = 4

    /**
     * Computes the hash of an entry.
     *
     * @param sequence zero-based position of the entry
     * @param previousHash hash of the preceding entry, or [GENESIS_HASH]
     * @param payload the recorded text
     * @return the lower-case hex SHA-256 digest
     * @throws AuditLogException with code `INVALID_PAYLOAD` when [payload] is malformed or too large
     */
    public fun compute(
        sequence: Int,
        previousHash: String,
        payload: String,
    ): String {
        if (!AuditChain.isAcceptablePayload(payload, AuditChain.MAX_PAYLOAD_BYTES)) {
            val message = "payload is malformed or exceeds ${AuditChain.MAX_PAYLOAD_BYTES} bytes"
            throw AuditLogException("INVALID_PAYLOAD", message)
        }
        val payloadBytes = payload.toByteArray(Charsets.UTF_8).size
        val material = "$DOMAIN\n$sequence\n${previousHash.length}\n$previousHash\n$payloadBytes\n$payload"
        return sha256Hex(material)
    }

    internal fun sha256Hex(text: String): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(text.toByteArray(Charsets.UTF_8))
        val out = StringBuilder(digest.size * 2)
        for (octet in digest) {
            val value = octet.toInt() and BYTE_MASK
            out.append(HEX_DIGITS[value shr NIBBLE_BITS]).append(HEX_DIGITS[value and NIBBLE_MASK])
        }
        return out.toString()
    }
}
