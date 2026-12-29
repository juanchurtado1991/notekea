package app.notekea.core.download.data

import app.notekea.core.data.JvmAppDispatchers
import app.notekea.core.download.domain.DownloadError
import app.notekea.core.download.domain.DownloadFile
import app.notekea.core.download.domain.InstallProgress
import kotlinx.coroutines.flow.last
import kotlinx.coroutines.runBlocking
import java.io.ByteArrayOutputStream
import java.nio.file.Files
import java.security.MessageDigest
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream
import kotlin.io.path.ExperimentalPathApi
import kotlin.io.path.deleteRecursively
import kotlin.io.path.readText
import kotlin.random.Random
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals

/** A program in a zip, from a real server to a real folder: whole and checked, or not installed at all. */
@OptIn(ExperimentalPathApi::class)
class ArchiveInstallerTest {
    private val root = Files.createTempDirectory("notekea-archives")
    private val client = KtorFileDownloader.client()
    private val installer = ArchiveInstaller(client, root.resolve(FOLDER), JvmAppDispatchers())
    private val servers = mutableListOf<RangeFileServer>()

    @AfterTest
    fun tearDown() {
        client.close()
        servers.forEach { it.close() }
        root.deleteRecursively()
    }

    @Test
    fun `a program is unpacked with what is beside it, without the unwanted, and its archive goes`() = runBlocking {
        val program = programOf(
            zipOf("tool/run" to "program", "tool/lib/one" to "library", "tool/jni/two" to "java", "other/file" to "no")
        )

        val before = installer.installed(program)
        val end = installer.install(program).last()
        val home = root.resolve(FOLDER).resolve(VERSION)

        val files = Files.walk(root).use { walk ->
            walk
                .filter { Files.isRegularFile(it) }
                .map { it.fileName.toString() }
                .sorted()
                .toList()
        }

        assertEquals<Any?>(
            listOf(null, InstallProgress.Installed, home.resolve("run"), "library", listOf("installed", "one", "run")),
            listOf(before, end, installer.installed(program), home.resolve("lib").resolve("one").readText(), files)
        )
    }

    @Test
    fun `a download that was cut goes on from its bytes`() = runBlocking {
        val program = programOf(zipOf("tool/run" to Random(seed = 3).nextBytes(400_000).joinToString()))
        val server = servers.single()
        server.cutAfter = 200_000

        val cut = installer.install(program).last()
        server.cutAfter = null
        val end = installer.install(program).last()

        assertEquals<Any>(
            listOf(InstallProgress.Failed(DownloadError.Network), InstallProgress.Installed, 2),
            listOf(cut, end, server.ranges.size)
        )
    }

    @Test
    fun `an archive that is not the one expected is never unpacked`() = runBlocking {
        val program = programOf(zipOf("tool/run" to "program"), sha256 = "0")

        val end = installer.install(program).last()

        assertEquals<Any?>(
            listOf(InstallProgress.Failed(DownloadError.ChecksumMismatch), null, false),
            listOf(end, installer.installed(program), Files.exists(root.resolve(FOLDER).resolve(VERSION)))
        )
    }

    @Test
    fun `an entry that leaves the folder is refused, and the program is not installed`() = runBlocking {
        val program = programOf(zipOf("tool/../../../escaped" to "out", "tool/run" to "program"))

        val end = installer.install(program).last()

        assertEquals<Any?>(
            listOf(InstallProgress.Failed(DownloadError.Storage), null, false),
            listOf(end, installer.installed(program), Files.exists(root.resolve("escaped")))
        )
    }

    private fun programOf(zip: ByteArray, sha256: String = sha256Of(zip)): ArchivedProgram {
        val server = RangeFileServer(zip).also { servers += it }

        return ArchivedProgram(
            DownloadFile("tool.zip", server.url, zip.size.toLong(), sha256),
            VERSION,
            "run",
            "tool"
        ) { "jni" !in it }
    }

    private companion object {
        const val FOLDER = "tools"
        const val VERSION = "1.0"

        fun zipOf(vararg entries: Pair<String, String>): ByteArray {
            val bytes = ByteArrayOutputStream()

            ZipOutputStream(bytes).use { zip ->
                entries.forEach { (name, content) ->
                    zip.putNextEntry(ZipEntry(name))
                    zip.write(content.toByteArray())
                }
            }

            return bytes.toByteArray()
        }

        fun sha256Of(bytes: ByteArray): String = MessageDigest
            .getInstance("SHA-256")
            .digest(bytes)
            .joinToString("") { "%02x".format(it) }
    }
}
