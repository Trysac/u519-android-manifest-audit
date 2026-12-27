package io.github.trysac.android_manifest_audit

import java.nio.file.Path

/** Audits AndroidManifest.xml text files. Binary manifests are not supported. */
public class ManifestAudit(
    private val config: AuditConfig = AuditConfig(),
) {
    /**
     * Audits the manifest at [path] and returns the findings sorted by line.
     *
     * @throws ManifestError when the manifest is unreadable, binary, too large or uses a DOCTYPE
     */
    public fun audit(path: Path): List<Finding> =
        Rules.check(ManifestParser.read(path, config.maxManifestBytes), config)

    /** Same as [audit] for a path given as text. */
    public fun audit(path: String): List<Finding> = audit(Path.of(path))

    /**
     * Returns the permissions and exported components present in [after] and absent from [before].
     *
     * @throws ManifestError when either manifest cannot be read
     */
    public fun compare(
        before: Path,
        after: Path,
    ): ManifestDiff {
        val old = ManifestParser.read(before, config.maxManifestBytes)
        val new = ManifestParser.read(after, config.maxManifestBytes)
        return ManifestDiff(
            (permissions(new) - permissions(old)).sorted().toSet(),
            (exported(new) - exported(old)).sorted().toSet(),
        )
    }

    /** Same as [compare] for paths given as text. */
    public fun compare(
        before: String,
        after: String,
    ): ManifestDiff = compare(Path.of(before), Path.of(after))

    private fun permissions(root: Node): Set<String> = root.permissionNodes().map { it.label() }.toSet()

    private fun exported(root: Node): Set<String> =
        root
            .components()
            .filter { Rules.isExported(it) }
            .map { it.label() }
            .toSet()
}
