# Security notes

## Threat model

`io.github.trysac:ktor-hashchain-audit-log` is a pure library without I/O.

Defended:

- Silent modification of a recorded entry: detected by verification, because the entry hash covers the sequence number, previous hash and payload.
- Deletion, reordering or insertion of entries: detected through sequence numbers and previous-hash links, even without a pinned head.
- Tail truncation, a recomputed last entry, and a whole chain rewritten from scratch: detected only when the verifier pins the head hash obtained outside the storage.
- Malformed or oversized payloads: rejected with `INVALID_PAYLOAD`; lone UTF-16 surrogates are refused.
- Hash-encoding ambiguity: the length-prefixed, versioned encoding prevents two entries from sharing an encoding, including payloads containing line breaks.

Not defended:

- An attacker who can rewrite the storage and the pinned head together, or who controls the verifier's head value.
- Tampering without a pinned head for tail truncation or full rewrite.
- Storage-level access control, encryption and durability: the default store is volatile memory.
- Denial of service through many appends: the log stops at `maxEntries` and rejects further appends with `LOG_FULL`.
- Concurrency across processes: thread safety applies within one `AuditLog` instance only.

Limits from the code: at most 100,000 entries, payload at most 65,536 UTF-8 bytes, well-formed UTF-16 only.

## Supply chain

Supply-chain controls are those of the factory: standard library only, dependencies pinned in `build.gradle.kts`, locked configurations in `gradle.lockfile`, OSV-Scanner over the locked dependencies, and actions pinned by commit SHA.

## Publishing

Releases are git tags; publishing to Maven Central needs a namespace account and a signing key, which are never stored in the repository.

To report a vulnerability, see [SECURITY.md](../SECURITY.md).
