package io.github.trysac.android_manifest_audit

private const val EXIT_FINDINGS = 1
private const val EXIT_USAGE = 2
private const val MAX_ECHO = 40
private const val MAX_MESSAGE = 200

internal class UsageException(
    message: String,
) : IllegalArgumentException(message)

internal class Options(
    val path: String,
    val failOn: Severity?,
    val json: Boolean,
    val allowed: Set<String>,
)

/**
 * Runs the command line: `[--fail-on low|medium|high] [--format text|json] [--allow PERMISSION] MANIFEST`.
 *
 * Returns 1 when a finding of the `--fail-on` severity or higher exists, 0 otherwise and 2 for a bad
 * argument or an unreadable manifest. Results go to [out], diagnostics to [err].
 */
public fun run(
    args: Array<String>,
    out: Appendable,
    err: Appendable,
): Int =
    try {
        execute(parseArgs(args), out)
    } catch (e: UsageException) {
        fail(err, e.message)
    } catch (e: ManifestError) {
        fail(err, e.code + ": " + e.message)
    } catch (e: java.nio.file.InvalidPathException) {
        fail(err, "invalid path: " + e.reason)
    } catch (
        @Suppress("TooGenericExceptionCaught") e: RuntimeException,
    ) {
        fail(err, e.javaClass.simpleName + ": " + e.message)
    }

private fun fail(
    err: Appendable,
    message: String?,
): Int {
    err.appendLine("error: " + message.orEmpty().take(MAX_MESSAGE))
    return EXIT_USAGE
}

private fun execute(
    options: Options,
    out: Appendable,
): Int {
    val findings = ManifestAudit(AuditConfig(allowedPermissions = options.allowed)).audit(options.path)
    out.appendLine(if (options.json) Report.json(findings) else Report.text(findings))
    val threshold = options.failOn
    return if (threshold != null && findings.any { it.severity >= threshold }) EXIT_FINDINGS else 0
}

internal fun parseArgs(args: Array<String>): Options {
    var failOn: Severity? = null
    var json = false
    val allowed = mutableSetOf<String>()
    val paths = mutableListOf<String>()
    var i = 0
    while (i < args.size) {
        val arg = args[i]
        when (arg) {
            "--fail-on" -> {
                failOn = severityArg(valueAt(args, ++i, arg))
            }

            "--format" -> {
                json = formatArg(valueAt(args, ++i, arg))
            }

            "--allow" -> {
                allowed += valueAt(args, ++i, arg)
            }

            else -> {
                if (arg.startsWith("--")) {
                    throw UsageException("unknown option ${arg.take(MAX_ECHO)}")
                } else {
                    paths +=
                        arg
                }
            }
        }
        i++
    }
    if (paths.size != 1) throw UsageException("exactly one manifest path is required")
    return Options(paths[0], failOn, json, allowed)
}

private fun valueAt(
    args: Array<String>,
    index: Int,
    option: String,
): String = args.getOrNull(index) ?: throw UsageException("$option needs a value")

private fun severityArg(value: String): Severity =
    runCatching { Severity.parse(value) }.getOrElse { throw UsageException("--fail-on must be low, medium or high") }

private fun formatArg(value: String): Boolean =
    when (value) {
        "json" -> true
        "text" -> false
        else -> throw UsageException("--format must be text or json")
    }
