# Security

Threat model: manifests come from build outputs and may be crafted.

Defended:
- External entities and DTDs: any `DOCTYPE` is refused with `ManifestError` (code `doctype`), so no file or URL is read.
- Resource limits: manifests above `maxManifestBytes` (4 MiB by default) and nesting deeper than 64 are refused.
- Binary manifests are refused with a clear message instead of being misparsed.
- Error messages are fixed strings and never echo manifest content; names in reports are cut at 200 characters.

Not defended:
- Manifests that are well-formed but misleading are analysed only by the six rules; anything outside MAN001 to MAN006 is not detected.
- Binary XML from an APK and network security configuration files are not analysed.
- Files are read without further checks on the path; the caller is responsible for choosing which manifests to read.

The tool reads files only; it uses no network and writes nothing.
