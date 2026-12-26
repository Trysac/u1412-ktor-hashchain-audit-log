# ktor-hashchain-audit-log

[![License: MIT](https://img.shields.io/badge/license-MIT-blue.svg)](LICENSE)
[![CI](https://github.com/Trysac/u1412-ktor-hashchain-audit-log/actions/workflows/ci.yml/badge.svg)](https://github.com/Trysac/u1412-ktor-hashchain-audit-log/actions/workflows/ci.yml)

Append-only audit log with SHA-256 hash-chained entries, integrity verification and export

## Problem

Audit logs that can be edited silently are weak evidence. Each entry of this library includes the hash of the previous entry, so a changed, deleted, reordered or inserted entry breaks the chain. The log can be verified in place and exported with its head hash so that a copy can be checked offline.

## Install

Maven coordinates `io.github.trysac:ktor-hashchain-audit-log`. Until it is published to Maven Central, build it from a release tag through JitPack (`https://jitpack.io`), then declare in `build.gradle.kts`:

```kotlin
dependencies {
    implementation("io.github.trysac:ktor-hashchain-audit-log:0.1.0")
}
```

Requires Java 21 or newer. No dependencies outside the Kotlin standard library.

## Usage

```kotlin
import io.github.trysac.ktor_hashchain_audit_log.*

fun main() {
    val log = AuditLog()
    log.append("account opened")
    log.append("deposit 100")
    val export = log.export()
    println(export.verify())
    val forged = export.entries.map { if (it.sequence == 0) it.copy(payload = "account closed") else it }
    println(AuditChain.verify(forged, export.headHash))
}
```

## API summary

- `AuditLog(maxEntries = 10_000, maxPayloadBytes = 4_096, store = InMemoryAuditStore())`: `append(payload): AuditEntry`, `entries()`, `head()`, `export(): AuditExport`, `verify(): VerificationResult`, `size`. Only appends; there is no update or delete operation.
- `AuditChain.verify(entries, expectedHead = null): VerificationResult`: pure verification of any chain; `Valid(entryCount, headHash)` or `Broken(index, reason)`.
- `AuditExport(headHash, entries).verify()`: verifies an exported copy against its head hash.
- `AuditHash.compute(sequence, previousHash, payload)`: SHA-256 hex over a versioned, length-prefixed encoding. `AuditHash.GENESIS_HASH` is 64 zeros.
- `AuditStore`: interface with `load()` and `add()`; `InMemoryAuditStore` is the volatile default.
- `Text.normalize(input)`: trims and lower-cases text.

Errors: every invalid input or configuration throws `AuditLogException` (an `IllegalArgumentException`) with a stable `code`: `LOG_FULL`, `INVALID_PAYLOAD`, `INVALID_CONFIG`, `TOO_MANY_ENTRIES`. `Text.normalize` throws `BlankInputException` for blank input.

Limits: at most `AuditChain.MAX_ENTRIES` (100,000) entries, payload at most `AuditChain.MAX_PAYLOAD_BYTES` (65,536) UTF-8 bytes, well-formed UTF-16 only. When the log is full, `append` fails with `LOG_FULL` instead of evicting an entry.

Options: `maxEntries` and `maxPayloadBytes` are set in the `AuditLog` constructor, each within the range given above.

Verification without a pinned head detects modified, deleted, reordered or inserted entries. Pinning the head also detects tail truncation and a full rewrite. See [SECURITY.md](docs/SECURITY.md) for the threat model.

## Documentation

- [Architecture](docs/ARCHITECTURE.md) and [decisions](docs/decisions/)
- [Testing](docs/TESTING.md) and [security](docs/SECURITY.md)
- [Project record](docs/PROJECT.md) and [stack](docs/STACK.md)
- [Changelog](CHANGELOG.md) and [contributing guide](CONTRIBUTING.md)

## License

[MIT](LICENSE) (c) 2026 Miguel Gomez
