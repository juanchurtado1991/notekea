package app.notekea.core.download.domain

import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** Two files, as a chat model and its reranker, install as one, resume, and stop at the first failure. */
class DownloadFilesUseCaseTest {
    private val storage = FakeDownloadStorage()
    private val downloader = FakeFileDownloader(storage)
    private val downloadFiles = DownloadFilesUseCase(storage, downloader)

    @Test
    fun `the reranker and the model download in turn, counted as one total, and both are installed`() = runTest {
        val progress = downloadFiles(listOf(RERANKER, MEDIUM), missingOf(MEDIUM)).toList()

        val done = progress.filterIsInstance<InstallProgress.Downloading>().map {
            it.doneBytes to it.totalBytes
        }

        assertEquals(
            listOf(0L, 20L, 40L, 40L, 140L, 240L),
            done.map { it.first }
        )

        assertTrue(
            done.all { it.second == 240L }
        )

        assertEquals(
            InstallProgress.Installed,
            progress.last()
        )

        assertEquals(
            setOf("reranker.gguf", "standard.gguf"),
            storage.installed
        )
    }

    @Test
    fun `a second model skips the installed reranker`() = runTest {
        storage.installed += RERANKER.fileName

        downloadFiles(listOf(RERANKER, SMALL), missingOf(SMALL)).toList()

        assertEquals(
            listOf("compact.gguf" to 0L),
            downloader.calls
        )
    }

    @Test
    fun `a paused download resumes from the bytes it kept`() = runTest {
        storage.installed += RERANKER.fileName
        storage.partial[SMALL.fileName] = 60

        val progress = downloadFiles(listOf(RERANKER, SMALL), missingOf(SMALL)).toList()

        assertEquals(
            listOf("compact.gguf" to 60L),
            downloader.calls
        )

        assertEquals(
            InstallProgress.Downloading(60, 100),
            progress.first()
        )
    }

    @Test
    fun `a file that downloaded whole but was never checked is only checked`() = runTest {
        storage.installed += RERANKER.fileName
        storage.partial[SMALL.fileName] = 100

        val progress = downloadFiles(listOf(RERANKER, SMALL), missingOf(SMALL)).toList()

        assertEquals(emptyList(), downloader.calls)

        assertEquals(
            InstallProgress.Installed,
            progress.last()
        )
    }

    @Test
    fun `too little disk says how much to free, before downloading anything`() = runTest {
        storage.freeSpace = 1_000

        val progress = downloadFiles(listOf(RERANKER, MEDIUM), missingOf(MEDIUM)).toList()

        val needed = 240L + 500_000_000L - 1_000L

        assertEquals(
            listOf(
                InstallProgress.Failed(DownloadError.NotEnoughDisk(needed))
            ),
            progress
        )

        assertEquals(emptyList(), downloader.calls)
    }

    @Test
    fun `a network failure stops before the model, keeping the reranker's bytes`() = runTest {
        downloader.failing += RERANKER.fileName

        val progress = downloadFiles(listOf(RERANKER, MEDIUM), missingOf(MEDIUM)).toList()

        assertEquals(
            InstallProgress.Failed(DownloadError.Network),
            progress.last()
        )

        assertEquals(
            20L,
            storage.partial[RERANKER.fileName]
        )

        assertEquals(
            listOf("reranker.gguf" to 0L),
            downloader.calls
        )
    }

    @Test
    fun `a damaged file fails its check and nothing is installed`() = runTest {
        storage.installed += RERANKER.fileName
        storage.corrupted += SMALL.fileName

        val progress = downloadFiles(listOf(RERANKER, SMALL), missingOf(SMALL)).toList()

        assertEquals(
            listOf(
                InstallProgress.Verifying,
                InstallProgress.Failed(DownloadError.ChecksumMismatch)
            ),
            progress.takeLast(2)
        )

        assertEquals(setOf("reranker.gguf"), storage.installed)
    }

    @Test
    fun `a resumed installation counts the files it began with, installed ones as done`() = runTest {
        storage.installed += RERANKER.fileName
        storage.partial[SMALL.fileName] = 60

        val progress = downloadFiles(listOf(RERANKER, SMALL), listOf(RERANKER, SMALL)).toList()

        assertEquals(
            InstallProgress.Downloading(100, 140),
            progress.first()
        )

        assertEquals(
            listOf("compact.gguf" to 60L),
            downloader.calls
        )
    }

    // What a first start counts: the files not installed yet.
    private suspend fun missingOf(file: DownloadFile): List<DownloadFile> = listOf(RERANKER, file).filterNot {
        storage.isInstalled(it)
    }

    private companion object {
        val RERANKER = fileOf("reranker", 40)
        val SMALL = fileOf("compact", 100)
        val MEDIUM = fileOf("standard", 200)

        fun fileOf(name: String, bytes: Long) = DownloadFile("$name.gguf", "https://files.test/$name.gguf", bytes, name)
    }
}
