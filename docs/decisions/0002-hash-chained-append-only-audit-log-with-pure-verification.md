# Hash-chained append-only audit log with pure verification

Status: accepted (generated, pending human review)

## Context

Audit logs that can be edited silently are weak evidence. The library must append entries, detect tampering, and export a log whose copy can be verified offline. The factory allows no runtime dependency for this change, so an HTTP adapter cannot be included.

## Decision

Each entry hash is SHA-256 over a versioned, length-prefixed encoding of the sequence number, the previous hash and the UTF-8 payload. The log has no update or delete operation; when it is full it rejects appends instead of evicting entries. Verification is a pure function over a list of entries, and export returns the entries with the head hash so that verification can be pinned to a head kept outside storage.

## Consequences

Modification, deletion, reordering and insertion are detected without a pinned head unless the attacker recomputes the following hashes. Tail truncation, a recomputed last entry and a full rewrite require a pinned head. The in-memory log is not durable and has no signatures or timestamps. HTTP routes are not part of this release and need an adapter with its own dependency decision.
