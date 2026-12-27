# Testing

## Running

```sh
java scripts/Gradle.java test   # JUnit 5 and jqwik tests
java scripts/Check.java         # every gate, as CI and the factory run it
```

## Tests that exist

- `ManifestAuditTest.kt`: example-based tests of rules MAN001 to MAN006, the `compare` function, the namespace-by-URI matching, DOCTYPE and binary refusal, the error codes (`malformed`, `not_manifest`, `too_deep`, `io`), the size limit, `Severity` parsing and the README example (`readmeExample`).
- `ManifestAuditPropertiesTest.kt`: a jqwik property test checking that MAN003 counts equal an oracle over random permission lists.
- `CliTest.kt`: command-line tests of exit codes 0, 1 and 2, `--allow`, `--format json`, JSON escaping, and a run as a separate process with `ProcessBuilder`.
- `Fixtures.kt`: helpers that write manifests to temporary directories.

## Policy

- Line coverage of the library (measured by Kover) must stay at or above 80 %; the gate fails below it.
- Tests exercise the public API and assert returned values, thrown exceptions and their messages.
- Tests are deterministic: no network, no wall clock, no dependence on test order.

## Layout

Tests live in `src/test/kotlin/` in the library's package, one `*Test.kt` class per area.
