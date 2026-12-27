package io.github.trysac.android_manifest_audit

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import org.junit.jupiter.api.io.TempDir
import java.nio.file.Path

/** Tests of the audit rules and the manifest reader. */
class ManifestAuditTest {
    private fun audit(
        dir: Path,
        body: String,
        config: AuditConfig = AuditConfig(),
    ): List<Finding> = ManifestAudit(config).audit(Fixtures.write(dir, Fixtures.doc(body)))

    private fun rules(findings: List<Finding>): List<Pair<String, Int>> = findings.map { it.rule to it.line }

    @Test
    fun reportsMissingExportedWithIntentFilter(
        @TempDir dir: Path,
    ) {
        val body =
            "<application android:allowBackup='false'>\n<activity android:name='.A'>\n" +
                "<intent-filter><action android:name='x'/></intent-filter>\n</activity>\n</application>"
        val findings = audit(dir, body)
        assertEquals(listOf("MAN001" to 3), rules(findings))
        assertEquals(".A", findings[0].component)
        assertEquals(Severity.HIGH, findings[0].severity)
    }

    @Test
    fun componentWithoutFilterIsNotReported(
        @TempDir dir: Path,
    ) {
        val body = "<application android:allowBackup='false'>\n<service android:name='.S'/>\n</application>"
        assertEquals(emptyList<Finding>(), audit(dir, body))
    }

    @Test
    fun reportsExportedWithoutPermission(
        @TempDir dir: Path,
    ) {
        val open =
            "<application android:allowBackup='false'>\n" +
                "<service android:name='.S' android:exported='true'/>\n</application>"
        assertEquals(listOf("MAN002" to 3), rules(audit(dir, open)))
        val guarded =
            "<application android:allowBackup='false'>\n" +
                "<service android:name='.S' android:exported='true' android:permission='p.X'/>\n</application>"
        assertEquals(emptyList<Finding>(), audit(dir, guarded))
        val provider =
            "<application android:allowBackup='false'>\n<provider android:name='.P' android:exported='true' " +
                "android:readPermission='p.R' android:writePermission='p.W'/>\n</application>"
        assertEquals(emptyList<Finding>(), audit(dir, provider))
        val readOnly =
            "<application android:allowBackup='false'>\n<provider android:name='.P' android:exported='true' " +
                "android:readPermission='p.R'/>\n</application>"
        assertEquals(listOf("MAN002" to 3), rules(audit(dir, readOnly)))
    }

    @Test
    fun launcherActivityIsNotReported(
        @TempDir dir: Path,
    ) {
        val filter =
            "<intent-filter><action android:name='android.intent.action.MAIN'/>" +
                "<category android:name='android.intent.category.LAUNCHER'/></intent-filter>"
        val launcher =
            "<application android:allowBackup='false'>\n<activity android:name='.L' android:exported='true'>\n" +
                "$filter\n</activity>\n</application>"
        assertEquals(emptyList<Finding>(), audit(dir, launcher))
        val mainOnly =
            "<application android:allowBackup='false'>\n<activity android:name='.L' android:exported='true'>\n" +
                "<intent-filter><action android:name='android.intent.action.MAIN'/></intent-filter>\n" +
                "</activity>\n</application>"
        assertEquals(listOf("MAN002" to 3), rules(audit(dir, mainOnly)))
    }

    @Test
    fun reportsDangerousPermissions(
        @TempDir dir: Path,
    ) {
        val body =
            "<uses-permission android:name='android.permission.READ_SMS'/>\n" +
                "<uses-permission android:name='android.permission.INTERNET'/>\n" +
                "<uses-permission-sdk-23 android:name='android.permission.CAMERA'/>\n" +
                "<application android:allowBackup='false'/>"
        val findings = audit(dir, body)
        assertEquals(listOf("MAN003" to 2, "MAN003" to 4), rules(findings))
        assertEquals("android.permission.READ_SMS", findings[0].component)
        val allowed =
            AuditConfig(allowedPermissions = setOf("android.permission.READ_SMS", "android.permission.CAMERA"))
        assertEquals(emptyList<Finding>(), audit(dir, body, allowed))
    }

    @Test
    fun backupRule(
        @TempDir dir: Path,
    ) {
        assertEquals(listOf("MAN004" to 2), rules(audit(dir, "<application/>")))
        assertEquals(listOf("MAN004" to 2), rules(audit(dir, "<application android:allowBackup='true'/>")))
        assertEquals(emptyList<Finding>(), audit(dir, "<application android:allowBackup='false'/>"))
        assertEquals(emptyList<Finding>(), audit(dir, "<application android:fullBackupContent='@xml/b'/>"))
        assertEquals(emptyList<Finding>(), audit(dir, "<application android:dataExtractionRules='@xml/d'/>"))
        assertEquals(emptyList<Finding>(), audit(dir, "<uses-permission android:name='android.permission.INTERNET'/>"))
    }

    @Test
    fun cleartextAndDebuggable(
        @TempDir dir: Path,
    ) {
        val body =
            "<application android:allowBackup='false' android:usesCleartextTraffic='true' " +
                "android:debuggable='true'/>"
        val findings = audit(dir, body)
        assertEquals(listOf("MAN005" to 2, "MAN006" to 2), rules(findings))
        assertEquals(Severity.MEDIUM, findings[0].severity)
        assertEquals(Severity.HIGH, findings[1].severity)
    }

    @Test
    fun namespaceIsMatchedByUri(
        @TempDir dir: Path,
    ) {
        val xml =
            "<manifest xmlns:x='${Fixtures.NS}'>\n<application x:allowBackup='false'>\n" +
                "<service x:name='.S' x:exported='true'/>\n</application>\n</manifest>"
        assertEquals(listOf("MAN002" to 3), rules(ManifestAudit().audit(Fixtures.write(dir, xml))))
        val other =
            "<manifest xmlns:android='http://example.com/other'>\n<application android:allowBackup='false'>\n" +
                "<service android:name='.S' android:exported='true'/>\n</application>\n</manifest>"
        val findings = ManifestAudit().audit(Fixtures.write(dir, other))
        assertTrue(findings.none { it.rule == "MAN002" })
    }

    @Test
    fun findingsAreSortedByLine(
        @TempDir dir: Path,
    ) {
        val body =
            "<application android:debuggable='true'>\n<service android:name='.S' android:exported='true'/>\n" +
                "</application>\n<uses-permission android:name='android.permission.READ_SMS'/>"
        val lines = audit(dir, body).map { it.line }
        assertEquals(lines.sorted(), lines)
        assertTrue(lines.size >= 3)
    }

    @Test
    fun refusesDoctype(
        @TempDir dir: Path,
    ) {
        val xml =
            "<!DOCTYPE manifest [<!ENTITY x SYSTEM 'file:///etc/passwd'>]>\n" +
                "<manifest xmlns:android='${Fixtures.NS}'>&x;</manifest>"
        val error = assertThrows<ManifestError> { ManifestAudit().audit(Fixtures.write(dir, xml)) }
        assertEquals("doctype", error.code)
    }

    @Test
    fun refusesBinaryManifest(
        @TempDir dir: Path,
    ) {
        val path = dir.resolve("AndroidManifest.xml")
        java.nio.file.Files
            .write(path, byteArrayOf(3, 0, 8, 0, 1, 2, 3))
        val error = assertThrows<ManifestError> { ManifestAudit().audit(path) }
        assertEquals("binary manifest is not supported", error.message)
        assertEquals("binary", error.code)
    }

    @Test
    fun rejectsBadInput(
        @TempDir dir: Path,
    ) {
        fun code(xml: String): String =
            assertThrows<ManifestError> { ManifestAudit().audit(Fixtures.write(dir, xml)) }.code
        assertEquals("malformed", code("<manifest"))
        assertEquals("malformed", code(""))
        assertEquals("not_manifest", code("<other/>"))
        assertEquals("too_deep", code("<manifest>" + "<a>".repeat(70) + "</a>".repeat(70) + "</manifest>"))
        val missing = assertThrows<ManifestError> { ManifestAudit().audit(dir.resolve("nope.xml")) }
        assertEquals("io", missing.code)
    }

    @Test
    fun enforcesSizeLimit(
        @TempDir dir: Path,
    ) {
        val path = Fixtures.write(dir, Fixtures.doc("<application/>"))
        val error = assertThrows<ManifestError> { ManifestAudit(AuditConfig(maxManifestBytes = 10)).audit(path) }
        assertEquals("too_large", error.code)
        assertThrows<IllegalArgumentException> { AuditConfig(maxManifestBytes = 0) }
    }

    @Test
    fun comparesManifests(
        @TempDir dir: Path,
    ) {
        val before =
            Fixtures.write(
                dir,
                Fixtures.doc(
                    "<uses-permission android:name='android.permission.CAMERA'/>\n<application>\n" +
                        "<service android:name='.S' android:exported='false'/>\n</application>",
                ),
                "before.xml",
            )
        val after =
            Fixtures.write(
                dir,
                Fixtures.doc(
                    "<uses-permission android:name='android.permission.CAMERA'/>\n" +
                        "<uses-permission android:name='android.permission.READ_SMS'/>\n<application>\n" +
                        "<service android:name='.S' android:exported='true'/>\n" +
                        "<activity android:name='.B' android:exported='true'/>\n</application>",
                ),
                "after.xml",
            )
        val diff = ManifestAudit().compare(before, after)
        assertEquals(setOf("android.permission.READ_SMS"), diff.addedPermissions)
        assertEquals(setOf(".B", ".S"), diff.addedExportedComponents)
        assertTrue(!diff.isEmpty)
        assertTrue(ManifestAudit().compare(after.toString(), after.toString()).isEmpty)
        assertTrue(ManifestAudit().compare(after, before).isEmpty)
    }

    @Test
    fun literalAttributeForms(
        @TempDir dir: Path,
    ) {
        val receiver =
            """<application android:allowBackup="false">""" +
                """<receiver android:name=".R"><intent-filter/></receiver></application>"""
        assertEquals(listOf("MAN001"), audit(dir, receiver).map { it.rule })
        val exported =
            """<application android:allowBackup="false">""" +
                """<receiver android:name=".R" android:exported="true"/></application>"""
        assertEquals(listOf("MAN002"), audit(dir, exported).map { it.rule })
        assertEquals(listOf("MAN004"), audit(dir, """<application android:allowBackup="true"/>""").map { it.rule })
        val flags =
            """<application android:allowBackup="false" android:usesCleartextTraffic="true" """ +
                """android:debuggable="true"/>"""
        assertEquals(listOf("MAN005", "MAN006"), audit(dir, flags).map { it.rule })
    }

    @Test
    fun diffType(
        @TempDir dir: Path,
    ) {
        val a = Fixtures.write(dir, Fixtures.doc("<application/>"), "a.xml")
        val diff: ManifestDiff = ManifestAudit().compare(a, a)
        assertTrue(diff.isEmpty)
    }

    @Test
    fun formatJsonLiteral(
        @TempDir dir: Path,
    ) {
        val args = "--format json".split(" ") + Fixtures.write(dir, Fixtures.doc("<application/>")).toString()
        val out = StringBuilder()
        assertEquals(0, run(args.toTypedArray(), out, StringBuilder()))
        assertTrue(out.startsWith("{\"findings\":"))
    }

    @Test
    fun severityParsing() {
        assertEquals(Severity.HIGH, Severity.parse("HIGH"))
        assertEquals("medium", Severity.MEDIUM.label)
        assertThrows<IllegalArgumentException> { Severity.parse("urgent") }
    }

    @Test
    fun readmeExample(
        @TempDir dir: Path,
    ) {
        val path = Fixtures.write(dir, Fixtures.doc("<application android:debuggable='true'/>"))
        val audit = ManifestAudit(AuditConfig(allowedPermissions = setOf("android.permission.CAMERA")))
        val lines = audit.audit(path.toString()).map { "${it.line} ${it.rule} ${it.severity}" }
        assertEquals(listOf("2 MAN004 LOW", "2 MAN006 HIGH"), lines)
    }
}
