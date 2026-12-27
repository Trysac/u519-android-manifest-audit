package io.github.trysac.android_manifest_audit

import kotlin.system.exitProcess

/** Command line entry point, a thin wrapper over [run]. */
public fun main(args: Array<String>) {
    val code = run(args, System.out, System.err)
    System.out.flush()
    System.err.flush()
    exitProcess(code)
}
