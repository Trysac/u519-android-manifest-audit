# Project record

## Objective

Audit merged AndroidManifest.xml files for risky permissions, exported components, backup settings, cleartext traffic and debug flags, so that such entries are seen before the store review.

## Scope

- In scope: the public API documented in [README.md](../README.md), documented and tested: `ManifestAudit`, `AuditConfig`, `Finding`, `Severity`, `ManifestDiff`, `ManifestError` and `run`.
- Out of scope: decoding binary XML from an APK, checking source code and network security configuration files, and anything that needs dependencies or I/O without an accepted ADR.

## Timeline

| Date | Event                                                 |
| ---- | ----------------------------------------------------- |
| 2026 | Repository created from the factory utility template. |

## Effort metrics

Measured values only; a value that has not been measured stays "pending measurement".

| Metric                  | Value               |
| ----------------------- | ------------------- |
| Tokens (input / output) | 278537 / 51480      |
| Hours (human)           | pending measurement |
| Cost (USD)              | 0.3753              |
