package io.github.trysac.android_manifest_audit

private const val BACKSLASH = '\\'

/** Renders findings as text or JSON. */
internal object Report {
    fun text(findings: List<Finding>): String =
        if (findings.isEmpty()) {
            "no findings"
        } else {
            findings.joinToString(
                "\n",
            ) { "${it.line}: ${it.rule} [${it.severity.label}] ${it.component}: ${it.message}" }
        }

    fun json(findings: List<Finding>): String =
        findings.joinToString(",", "{" + quote("findings") + ":[", "]}") { obj(it) }

    private fun obj(f: Finding): String =
        listOf(
            "rule" to quote(f.rule),
            "severity" to quote(f.severity.label),
            "line" to f.line.toString(),
            "component" to quote(f.component),
            "message" to quote(f.message),
        ).joinToString(",", "{", "}") { (key, value) -> quote(key) + ":" + value }

    private fun quote(s: String): String =
        buildString {
            append('"')
            for (c in s) appendEscaped(c)
            append('"')
        }

    private fun StringBuilder.appendEscaped(c: Char) {
        when {
            c == '"' || c == BACKSLASH -> append(BACKSLASH).append(c)
            c == '\n' -> append(BACKSLASH).append('n')
            c == '\r' -> append(BACKSLASH).append('r')
            c == '\t' -> append(BACKSLASH).append('t')
            c < ' ' -> append(BACKSLASH).append("u%04x".format(c.code))
            else -> append(c)
        }
    }
}
