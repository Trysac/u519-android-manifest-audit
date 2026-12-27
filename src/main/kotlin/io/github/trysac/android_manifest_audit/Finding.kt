package io.github.trysac.android_manifest_audit

/** One audit result. */
public data class Finding(
    /** Rule identifier, for example MAN001. */
    public val rule: String,
    /** Severity of the rule. */
    public val severity: Severity,
    /** Line of the element in the manifest (where its start tag ends). */
    public val line: Int,
    /** Component, permission or application the finding is about. */
    public val component: String,
    /** Human readable explanation. */
    public val message: String,
)
