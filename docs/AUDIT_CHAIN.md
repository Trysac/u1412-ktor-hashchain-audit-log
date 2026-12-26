# Audit chain

This document describes the entry format, verification and threat model of the audit log in the package `io.github.trysac.ktor_hashchain_audit_log`.

## Entry format

Each entry has a zero-based `sequence`, a `payload` (well-formed UTF-16, at most 4096 UTF-8 bytes by default), a `previousHash` (64 zero characters for the first entry) and a `hash`.

The `hash` is the lower-case hex SHA-256 of this UTF-8 text, with lines separated by LF: the domain tag `ktor-hashchain-audit-log/v1`, the sequence in decimal, the length in characters of `previousHash`, `previousHash`, the length of the payload in UTF-8 bytes, and the payload. The length prefixes make every encoding unambiguous.

## Operations

- Append adds an entry at the end of the log. The public API has no update or delete operation.
- Verify walks the chain from the first entry and returns `Valid` or `Broken` with the index of the first broken entry and a fixed reason.
- Export returns the entries with the head hash. `AuditExport.verify()` checks a copy offline.

## Limits

| Limit | Default | Hard limit |
|---|---|---|
| entries per log | 10000 | 100000 |
| payload size in UTF-8 bytes | 4096 | 65536 |

When a log is full, appends fail with the code `LOG_FULL`. Entries are never evicted, because eviction would break the chain.

## Threat model

Without a pinned head hash, verification detects a modified, deleted, reordered or inserted entry when the attacker does not recompute the hashes that follow it.

A pinned head hash, kept outside the store (for example the head that was handed to an auditor), also detects a truncated tail, a last entry that was recomputed, and a chain rewritten from scratch.

Not protected: an attacker who can rewrite both the store and the pinned head; signatures, timestamps and authentication, which this library does not provide; durability, because the log is in memory.
