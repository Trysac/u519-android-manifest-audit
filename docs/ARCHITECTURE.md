# Architecture

`android-manifest-audit` is a plain Kotlin/JVM library (no Android SDK, no dependencies).

- `ManifestParser` reads bytes with a size limit, rejects the binary XML magic, and parses with a namespace-aware SAX parser with `disallow-doctype-decl` and secure processing, so entities are never resolved. Depth is limited to 64. Only attributes of the namespace URI `http://schemas.android.com/apk/res/android` are kept, so the prefix does not matter.
- `Node` is a small element tree with line numbers.
- `Rules` applies MAN001 to MAN006 and sorts findings by line then rule.
- `ManifestAudit` is the public entry point (`audit`, `compare`); `ManifestError` carries a stable `code`.
- `Cli.kt` (`run`) and `Main.kt` (`main`) provide the command line; `Report` renders text and JSON.

Exit codes: 0 clean, 1 findings at or above `--fail-on`, 2 usage or manifest error.
