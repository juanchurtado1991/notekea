package app.notekea.core.download.data

import app.notekea.core.data.JvmAppDispatchers
import app.notekea.core.domain.Outcome
import app.notekea.core.download.domain.DownloadError
import app.notekea.core.download.domain.DownloadFile
import app.notekea.core.download.domain.DownloadStep
import io.ktor.client.HttpClient
import io.ktor.client.engine.okhttp.OkHttp
import kotlinx.coroutines.flow.last
import kotlinx.coroutines.runBlocking
import java.nio.file.Files
import java.security.MessageDigest
import kotlin.io.path.ExperimentalPathApi
import kotlin.io.path.deleteRecursively
import kotlin.random.Random
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * The model manager on real files and a real HTTP server: a model downloads with Ktor, resumes with a `Range`, survives
 * a server that ignores it or a dropped connection, and is installed only when its SHA-256 matches.
 */
@OptIn(ExperimentalPathApi::class)
class DownloadsOnDiskTest {
    private val bytes = Random(seed = 7).nextBytes(300_000)
    private val server = RangeFileServer(bytes)
    private val root = Files.createTempDirectory(TEMP_PREFIX)
    private val folder = DownloadFolder(root.resolve(MODELS))
    private val dispatchers = JvmAppDispatchers()
    private val client = HttpClient(OkHttp) { expectSuccess = false }
    private val downloader = KtorFileDownloader(
        client,
        folder,
        dispatchers
    )
    private val storage = NioDownloadStorage(folder, dispatchers)
    private val file = DownloadFile(
        FILE_NAME,
        server.url,
        bytes.size.toLong(),
        sha256(bytes)
    )

    @AfterTest
    fun tearDown() {
        client.close()
        server.close()
        root.deleteRecursively()
    }

    // A folder with a file in it stands for a file the system keeps, as one in use on Windows.
    @Test
    fun `a file the disk does not delete is a failure, never thrown`() = runBlocking {
        val kept = folder.installed(file)
        Files.createDirectories(kept)
        Files.createFile(kept.resolve("in-use"))

        assertEquals(Outcome.Failure(DownloadError.Storage), storage.delete(file))
    }

    @Test
    fun `a whole download is checked and installed under its own name`() = runBlocking {
        val finished = downloader.download(file, 0).last()

        val installed = storage.verifyAndInstall(file)

        assertEquals(
            DownloadStep.Finished(Outcome.Success(Unit)),
            finished
        )

        assertEquals(
            Outcome.Success(Unit),
            installed
        )

        assertContentEquals(
            bytes,
            Files.readAllBytes(folder.installed(file))
        )

        assertEquals(
            true to 0L,
            storage.isInstalled(file = file) to storage.partialBytes(file)
        )
    }

    @Test
    fun `a server that sends more than the file has is not written to the disk on and on`() = runBlocking {
        val small = file.copy(sizeBytes = 1_000)

        val finished = downloader.download(small, 0).last()

        assertEquals(DownloadStep.Finished(Outcome.Failure(DownloadError.Network)), finished)
        assertEquals(true, storage.partialBytes(small) < bytes.size)
    }

    @Test
    fun `a dropped connection keeps its bytes, and the next try asks only for the rest`() = runBlocking {
        server.cutAfter = 100_000

        val dropped = downloader.download(file, 0).last()

        val kept = storage.partialBytes(file)
        server.cutAfter = null

        downloader.download(file, kept).last()

        assertEquals(
            DownloadStep.Finished(
                Outcome.Failure(DownloadError.Network)
            ),
            dropped
        )

        // What reaches the disk before the cut depends on the machine's buffers, never more than was sent.
        assertTrue(
            kept in 0L..100_000L,
            "kept $kept bytes"
        )

        assertEquals(
            listOf(
                null,
                "bytes=$kept-".takeIf { kept > 0 }
            ),
            server.ranges
        )

        assertEquals(
            Outcome.Success(Unit),
            storage.verifyAndInstall(file)
        )
    }

    @Test
    fun `a server that ignores the range sends the whole file, which starts over`() = runBlocking {
        Files.createDirectories(folder.root)

        Files.write(
            folder.partial(file),
            bytes.copyOfRange(0, 1_000)
        )

        server.ignoresRange = true

        downloader.download(file, 1_000).last()

        assertContentEquals(
            bytes,
            Files.readAllBytes(folder.partial(file))
        )
    }

    @Test
    fun `a server error is a network failure that writes nothing`() = runBlocking {
        server.status = 404

        val finished = downloader.download(file, 0).last()

        assertEquals(
            DownloadStep.Finished(Outcome.Failure(DownloadError.Network)),
            finished
        )

        assertEquals(
            0L,
            storage.partialBytes(file)
        )
    }

    @Test
    fun `a file that does not match its checksum is deleted, never installed`() = runBlocking {
        val wrong = file.copy(sha256 = sha256(byteArrayOf(1)))

        downloader.download(wrong, 0).last()

        val installed = storage.verifyAndInstall(wrong)

        assertEquals(
            Outcome.Failure(DownloadError.ChecksumMismatch),
            installed
        )

        assertEquals(
            false to 0L,
            storage.isInstalled(file = wrong) to storage.partialBytes(wrong)
        )
    }

    @Test
    fun `deleting removes the installed file, and the disk reports free space`() = runBlocking {
        downloader.download(file, 0).last()

        storage.verifyAndInstall(file)

        storage.delete(file)

        assertEquals(
            false,
            storage.isInstalled(file)
        )

        assertEquals(
            true,
            requireNotNull(storage.freeBytes().valueOrNull()) > 0
        )
    }

    @Test
    fun `a models folder that cannot be written is a storage failure, not a network one`() = runBlocking {
        Files.writeString(folder.root, "not a folder")

        val finished = downloader.download(file, 0).last()

        assertEquals(
            DownloadStep.Finished(
                Outcome.Failure(DownloadError.Storage)
            ),
            finished
        )

        assertEquals<Any>(
            listOf(false, 0L, Outcome.Failure(DownloadError.Storage)),
            listOf(storage.isInstalled(file), storage.partialBytes(file), storage.freeBytes())
        )
    }

    private companion object {
        const val FILE_NAME = "model.gguf"
        const val MODELS = "models"
        const val TEMP_PREFIX = "notekea-models"

        fun sha256(bytes: ByteArray): String = MessageDigest
            .getInstance("SHA-256")
            .digest(bytes)
            .joinToString("") { "%02x".format(it) }
    }
}
