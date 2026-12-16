# Testing

## Running

```sh
java scripts/Gradle.java test   # JUnit 5 and jqwik tests
java scripts/Check.java         # every gate, as CI and the factory run it
```

## Test files

- `AuditChainTest.kt`: verification against modified, deleted, first-entry deleted, reordered and inserted entries; whole-chain rewrite and tail truncation with and without a pinned head; empty chain; wrong first previous hash; malformed and oversized payloads; the entry limit; payload acceptance rules.
- `AuditHashTest.kt`: SHA-256 standard vectors, genesis hash, dependence of `compute` on sequence, previous hash and payload, separation of payloads with embedded line breaks, rejection of invalid payloads.
- `AuditLogTest.kt`: linking of appended entries, absence of update or delete methods, default limits, empty log, snapshot semantics of `entries()`, full-log rejection, byte-based payload limit, surrogate handling, configuration range checks, concurrent appends from four threads, export and offline verification, tampered export.
- `AuditPropertiesTest.kt` (jqwik): honest chains verify; a modified payload is reported at its index; a deletion before the tail is detected; a truncated chain fails against the pinned head.
- `StoreTamperTest.kt`: modify, delete, reorder and insert performed directly in a custom `AuditStore`.
- `TextTest.kt`: trimming and lower-casing; rejection of blank input with `BlankInputException`.
- `TextPropertiesTest.kt` (jqwik): idempotence and absence of surrounding whitespace in `Text.normalize`.

## Policy

- Line coverage of the library (measured by Kover) must stay at or above 80 %; the gate fails below it.
- Tests exercise the public API and assert returned values, thrown exceptions and their codes or messages.
- Property tests (jqwik `@Property`) state invariants.
- Each bug fix starts with a failing test that reproduces it.
- Tests are deterministic: no network, no wall clock, no dependence on test order.

## Tiers

- Local tier: all unit and property tests above.
- CI tier: conformance tests tagged `@Tag("conformance")`, run when `FABRICA_CI=1` is set. None exist in this repository yet.

## Layout

Tests live in `src/test/kotlin/` in the library's package, one `*Test.kt` class per area.
