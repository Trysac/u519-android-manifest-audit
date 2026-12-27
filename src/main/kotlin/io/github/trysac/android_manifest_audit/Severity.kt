package io.github.trysac.android_manifest_audit

/** Severity of a finding, ordered from the least to the most serious. */
public enum class Severity {
    /** Hardening advice. */
    LOW,

    /** A risk that depends on context. */
    MEDIUM,

    /** A likely exposure. */
    HIGH,
    ;

    /** Lower-case name used in reports and on the command line. */
    public val label: String get() = name.lowercase()

    /** Parsing helpers. */
    public companion object {
        /**
         * Parses [text] (case-insensitive) into a severity.
         *
         * @throws IllegalArgumentException when [text] is not low, medium or high
         */
        public fun parse(text: String): Severity =
            entries.firstOrNull { it.label == text.lowercase() }
                ?: throw IllegalArgumentException("severity must be low, medium or high")
    }
}
