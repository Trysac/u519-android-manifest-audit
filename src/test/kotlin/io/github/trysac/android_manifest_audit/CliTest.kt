package io.github.trysac.android_manifest_audit

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.nio.file.Path
import java.util.concurrent.TimeUnit

/** Tests of the command line, including a separate process. */
class CliTest {
    private class Result(
        val code: Int,
        val out: String,
        val err: String,
    )

    private fun exec(vararg args: String): Result {
        val out = StringBuilder()
        val err = StringBuilder()
        val code = run(arrayOf(*args), out, err)
        return Result(code, out.toString(), err.toString())
    }

    private fun manifest(
        dir: Path,
        body: String,
    ): String = Fixtures.write(dir, Fixtures.doc(body)).toString()

    private val debuggable = "<application android:allowBackup='false' android:debuggable='true'/>"
    private val clean = "<application android:allowBackup='false'/>"

    @Test
    fun failOnHighReturnsOneWhenHighFindingExists(
        @TempDir dir: Path,
    ) {
        val path = manifest(dir, debuggable)
        val out = StringBuilder()
        val err = StringBuilder()
        assertEquals(1, run(arrayOf("--fail-on", "high", path), out, err))
        assertTrue(out.contains("MAN006"))
    }

    @Test
    fun failOnHighReturnsZeroOtherwise(
        @TempDir dir: Path,
    ) {
        assertEquals(0, exec("--fail-on", "high", manifest(dir, clean)).code)
        assertEquals("no findings\n", exec(manifest(dir, clean)).out)
        assertEquals(0, exec(manifest(dir, debuggable)).code)
    }

    @Test
    fun failOnUsesSeverityOrder(
        @TempDir dir: Path,
    ) {
        val path = manifest(dir, "<application/>")
        assertEquals(0, exec("--fail-on", "medium", path).code)
        assertEquals(1, exec("--fail-on", "low", path).code)
    }

    @Test
    fun allowOptionSilencesPermission(
        @TempDir dir: Path,
    ) {
        val path = manifest(dir, "<uses-permission android:name='android.permission.CAMERA'/>\n$clean")
        assertEquals(1, exec("--fail-on", "medium", path).code)
        assertEquals(0, exec("--fail-on", "medium", "--allow", "android.permission.CAMERA", path).code)
    }

    @Test
    fun badArgumentsReturnTwo(
        @TempDir dir: Path,
    ) {
        val path = manifest(dir, clean)
        assertEquals(2, exec("--fail-on", "urgent", path).code)
        assertTrue(exec("--fail-on", "urgent", path).err.contains("--fail-on"))
        assertEquals(2, exec(path, "--fail-on").code)
        assertEquals(2, exec("--bogus", path).code)
        assertEquals(2, exec().code)
        assertEquals(2, exec(path, path).code)
        assertEquals(2, exec("--format", "xml", path).code)
    }

    @Test
    fun unreadableManifestReturnsTwo(
        @TempDir dir: Path,
    ) {
        val result = exec(dir.resolve("missing.xml").toString())
        assertEquals(2, result.code)
        assertTrue(result.err.startsWith("error: io"))
    }

    @Test
    fun nulInPathReturnsTwo() {
        val result = exec("bad\u0000path.xml")
        assertEquals(2, result.code)
        assertTrue(result.err.startsWith("error: "))
    }

    @Test
    fun jsonFormat(
        @TempDir dir: Path,
    ) {
        val result = exec("--format", "json", manifest(dir, debuggable))
        assertTrue(result.out.startsWith("""{"findings":[{"""))
        assertTrue(result.out.contains(""""rule":"MAN006","severity":"high","line":2"""))
        assertEquals("""{"findings":[]}""" + "\n", exec("--format", "json", manifest(dir, clean)).out)
        assertTrue(exec("--format", "text", manifest(dir, debuggable)).out.contains("[high]"))
    }

    @Test
    fun jsonEscapesSpecialCharacters() {
        val component = "a" + '"' + "b" + '\\' + "c" + '\n' + '\u0001' + '\r' + '\t'
        val json = Report.json(listOf(Finding("R", Severity.LOW, 1, component, "m")))
        val expected =
            """{"findings":[{"rule":"R","severity":"low","line":1,"component":"a\"b\\c\n\u0001\r\t",""" +
                """"message":"m"}]}"""
        assertEquals(expected, json)
    }

    @Test
    fun runsAsSeparateProcess(
        @TempDir dir: Path,
    ) {
        val path = manifest(dir, debuggable)
        val java = Path.of(System.getProperty("java.home"), "bin", "java").toString()
        val process =
            ProcessBuilder(
                java,
                "-cp",
                System.getProperty("java.class.path"),
                "io.github.trysac.android_manifest_audit.MainKt",
                "--fail-on",
                "high",
                path,
            ).start()
        val stdout = process.inputStream.bufferedReader().readText()
        val stderr = process.errorStream.bufferedReader().readText()
        assertTrue(process.waitFor(60, TimeUnit.SECONDS))
        assertEquals(1, process.exitValue())
        assertTrue(stdout.contains("MAN006"), stdout + stderr)
    }
}
