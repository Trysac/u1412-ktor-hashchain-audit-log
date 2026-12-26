# Changelog

All notable changes to this project are documented in this file.

The format is based on [Keep a Changelog](https://keepachangelog.com/en/1.1.0/), and this project
adheres to [Semantic Versioning](https://semver.org/spec/v2.0.0.html).

## [Unreleased]

### Added

- Added `AuditLog`, `AuditChain`, `AuditExport` and `VerificationResult`: an append-only, SHA-256 hash-chained audit log with verification that reports the first broken entry, and export with the head hash for offline verification.
- Initial project structure from the factory utility template.
