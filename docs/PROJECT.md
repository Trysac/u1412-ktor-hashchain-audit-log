# Project record

## Objective

Provide an append-only audit log whose entries form a SHA-256 hash chain, so that any modification, deletion or reordering of recorded entries can be detected, and so that a log can be exported and verified offline.

## Scope

- In scope: the in-memory append-only `AuditLog`, the pure chain verification in `AuditChain`, export with head hash via `AuditExport`, the hashing in `AuditHash`, and the storage interface `AuditStore` with its volatile implementation.
- Out of scope: an HTTP layer or Ktor routes (not implemented; no dependency is allowed), persistent storage, network I/O, and any feature that needs a dependency outside the Kotlin standard library without an accepted ADR.

## Timeline

| Date | Event |
|---|---|
| 2026 | Repository created from the factory utility template. |

## Effort metrics

Measured values only; a value that has not been measured stays "pending measurement".

| Metric | Value |
|---|---|
| Tokens (input / output) | 113458 / 80317 |
| Hours (human) | pending measurement |
| Cost (USD) | 0.1280 |

## Factory run u1412 (measured from API usage)

| Date (UTC) | Phase | Model | Batch | Input | Output | Cache write | Cache read | Cost (USD) |
|---|---|---|---|---|---|---|---|---|
| 2026-12-15 | generation | claude-haiku-5-5 | yes | 836 | 71589 | 7434 | 0 | 0.0187 |
| 2026-12-15 | audit | claude-sonnet-5-5 | yes | 6 | 829 | 15394 | 16454 | 0.0358 |
| 2026-12-16 | fix-1 | claude-sonnet-5-5 | yes | 14 | 3821 | 24310 | 74209 | 0.0715 |
| 2026-12-16 | docs | claude-haiku-5-5 | yes | 21939 | 4078 | 0 | 0 | 0.0021 |

Total: $0.1280. Prices: Anthropic list prices. Providers serve the current version of each model id, so the date tells which version answered; versions, launch stages and price sources per line are in the factory's model register (docs/MODELS.md).

### Run summary

| Field | Value |
|---|---|
| Configuration | config-3 |
| Generation model | claude-haiku-5-5 |
| Generation effort | high |
| Fix rounds | 1 |
| Elapsed (queue to ready) | 358.6 min |

| Round | Gate results |
|---|---|
| 0 | format ok, lint ok, semgrep ok, tests ok, docs ok, secrets ok, audit ok, osv ok |
| 1 | format ok, lint ok, semgrep ok, tests ok, docs ok, secrets ok, audit ok, osv ok |
