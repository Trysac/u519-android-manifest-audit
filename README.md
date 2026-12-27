# android-manifest-audit

Audits merged `AndroidManifest.xml` text files for risky permissions, exported components, backup, cleartext traffic and debug flags. A library can add an exported component or a dangerous permission to the merged manifest without anyone noticing until the store review; this tool reports such entries earlier.

## Installation

The package is not published. Install from the repository:

```
git clone https://github.com/Trysac/u519-android-manifest-audit
cd u519-android-manifest-audit
java scripts/Gradle.java build
```

To use it from another Gradle project, clone it next to your project and use a composite build in your `settings.gradle.kts`:

```kotlin
includeBuild("../u519-android-manifest-audit")
```

then depend on `io.github.trysac:android-manifest-audit:0.1.0`.

## Usage

```kotlin
import io.github.trysac.android_manifest_audit.AuditConfig
import io.github.trysac.android_manifest_audit.ManifestAudit

fun report() {
    val audit = ManifestAudit(AuditConfig(allowedPermissions = setOf("android.permission.CAMERA")))
    for (f in audit.audit("AndroidManifest.xml")) {
        println("${f.line} ${f.rule} ${f.severity} ${f.message}")
    }
    val diff = audit.compare("before.xml", "after.xml")
    println(diff.addedPermissions)
}
```

Command line (`run(args, out, err)`, or `MainKt` on the class path):

```
[--fail-on low|medium|high] [--format text|json] [--allow PERMISSION] MANIFEST
```

Exit code 1 when a finding of the `--fail-on` severity or higher exists, 0 otherwise, 2 for a bad argument or an unreadable manifest.

## API summary

- `ManifestAudit(config).audit(path)` returns `List<Finding>` sorted by line. Each `Finding` has `rule`, `severity`, `line`, `component` and `message`.
- `ManifestAudit(config).compare(before, after)` returns a `ManifestDiff` with `addedPermissions` and `addedExportedComponents`.
- `AuditConfig(allowedPermissions, maxManifestBytes)`: `maxManifestBytes` defaults to 4 MiB and must be positive.
- `Severity` is `LOW`, `MEDIUM` or `HIGH`; `Severity.parse` is case-insensitive.
- `ManifestError` carries a stable `code`: `binary`, `doctype`, `malformed`, `too_large`, `too_deep`, `io` or `not_manifest`.

## Rules

| Rule | Severity | Meaning |
|---|---|---|
| MAN001 | high | component with an intent filter and no `android:exported` (API 31) |
| MAN002 | high | `android:exported="true"` without a permission (a provider counts as protected only with both `readPermission` and `writePermission`; any component with a MAIN/LAUNCHER intent filter is exempt) |
| MAN003 | medium | dangerous permission not in `allowedPermissions` |
| MAN004 | low | backup allowed or unset without `fullBackupContent` or `dataExtractionRules` |
| MAN005 | medium | `usesCleartextTraffic="true"` |
| MAN006 | high | `debuggable="true"` |

The reported line is the line where the element's start tag ends. Manifests with a `DOCTYPE` are refused with code `doctype`, and binary manifests fail with `binary manifest is not supported`. Binary XML from an APK, source code and network security configuration files are not analysed.

See [docs/SECURITY.md](docs/SECURITY.md) for the threat model and limits.

## What was tested

The logic ran on the JVM only (unit, property and command-line process tests). Nothing ran on a device, an emulator or iOS. No external conformance suite was run.

## How to verify

```
java scripts/Gradle.java test
java scripts/Check.java
```

The library example above is mirrored by the test `readmeExample`.

## License

MIT.
