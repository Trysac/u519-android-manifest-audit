package io.github.trysac.android_manifest_audit

/** What a second manifest added compared with a first one. */
public data class ManifestDiff(
    /** Permissions requested only by the second manifest, sorted. */
    public val addedPermissions: Set<String>,
    /** Names of components exported only by the second manifest, sorted. */
    public val addedExportedComponents: Set<String>,
) {
    /** True when nothing was added. */
    public val isEmpty: Boolean get() = addedPermissions.isEmpty() && addedExportedComponents.isEmpty()
}
