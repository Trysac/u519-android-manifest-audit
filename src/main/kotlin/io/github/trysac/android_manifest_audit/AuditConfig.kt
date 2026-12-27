package io.github.trysac.android_manifest_audit

private const val DEFAULT_MAX_BYTES = 4_194_304

/** Configuration of an audit. */
public data class AuditConfig(
    /** Dangerous permissions that are accepted and not reported by MAN003. */
    public val allowedPermissions: Set<String> = emptySet(),
    /** Largest manifest, in bytes, that is read. */
    public val maxManifestBytes: Int = DEFAULT_MAX_BYTES,
) {
    init {
        require(maxManifestBytes > 0) { "maxManifestBytes must be positive" }
    }
}
