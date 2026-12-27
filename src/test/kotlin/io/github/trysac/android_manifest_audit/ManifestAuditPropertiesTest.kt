package io.github.trysac.android_manifest_audit

import net.jqwik.api.Arbitraries
import net.jqwik.api.Arbitrary
import net.jqwik.api.ForAll
import net.jqwik.api.Property
import net.jqwik.api.Provide
import org.junit.jupiter.api.Assertions.assertEquals
import java.nio.file.Files

/** Property tests of MAN003 against an obviously correct oracle. */
class ManifestAuditPropertiesTest {
    private val pool =
        listOf(
            "android.permission.READ_SMS",
            "android.permission.INTERNET",
            "android.permission.CAMERA",
            "com.example.CUSTOM",
        )
    private val dangerous = setOf("android.permission.READ_SMS", "android.permission.CAMERA")

    /** Provides indexes into the permission pool. */
    @Provide
    fun picks(): Arbitrary<List<Int>> =
        Arbitraries
            .integers()
            .between(0, 3)
            .list()
            .ofMaxSize(8)

    /** Every dangerous permission line is reported exactly once. */
    @Property(tries = 25)
    fun dangerousPermissionCountMatchesOracle(
        @ForAll("picks") picks: List<Int>,
    ) {
        val body =
            picks.joinToString("\n") { "<uses-permission android:name='${pool[it]}'/>" } +
                "\n<application android:allowBackup='false'/>"
        val dir = Files.createTempDirectory("manifest-audit")
        try {
            val path = Fixtures.write(dir, Fixtures.doc(body))
            val got = ManifestAudit().audit(path).count { it.rule == "MAN003" }
            assertEquals(picks.count { pool[it] in dangerous }, got)
        } finally {
            dir.toFile().deleteRecursively()
        }
    }
}
