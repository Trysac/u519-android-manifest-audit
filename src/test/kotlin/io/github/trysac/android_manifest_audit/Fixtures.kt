package io.github.trysac.android_manifest_audit

import java.nio.file.Files
import java.nio.file.Path

/** Helpers that write manifests for tests. */
internal object Fixtures {
    const val NS = "http://schemas.android.com/apk/res/android"

    fun doc(body: String): String = "<manifest xmlns:android='$NS'>\n$body\n</manifest>"

    fun write(
        dir: Path,
        xml: String,
        name: String = "AndroidManifest.xml",
    ): Path = Files.writeString(dir.resolve(name), xml)
}
