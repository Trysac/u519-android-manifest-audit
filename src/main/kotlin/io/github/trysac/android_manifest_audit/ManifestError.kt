package io.github.trysac.android_manifest_audit

/**
 * Raised when a manifest cannot be read safely. The message never contains manifest content.
 */
public class ManifestError(
    /** Stable machine-readable code: binary, doctype, malformed, too_large, too_deep, io or not_manifest. */
    public val code: String,
    message: String,
    cause: Throwable? = null,
) : IllegalArgumentException(message, cause)
