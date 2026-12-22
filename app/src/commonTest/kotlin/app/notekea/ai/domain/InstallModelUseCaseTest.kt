package app.notekea.ai.domain

import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** The chat model and the reranker install as one, resume, and stop at the first failure. */
class InstallModelUseCaseTest {
    private val storage = FakeModelStorage()
    private val downloader = FakeModelDownloader(storage)
    private val install = InstallModelUseCase(storage, downloader)

    @Test
    fun `the reranker and the model download in turn, counted as one total, and both are installed`() = runTest {
        val progress = install(
            ModelCatalogs.medium,
            ModelCatalogs.reranker,
            missingOf(ModelCatalogs.medium)
        ).toList()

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
        storage.installed += ModelCatalogs.reranker.fileName

        install(ModelCatalogs.small, ModelCatalogs.reranker, missingOf(ModelCatalogs.small)).toList()

        assertEquals(
            listOf("compact.gguf" to 0L),
            downloader.calls
        )
    }

    @Test
    fun `a paused download resumes from the bytes it kept`() = runTest {
        storage.installed += ModelCatalogs.reranker.fileName
        storage.partial[ModelCatalogs.small.file.fileName] = 60

        val progress = install(
            ModelCatalogs.small,
            ModelCatalogs.reranker,
            missingOf(ModelCatalogs.small)
        ).toList()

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
        storage.installed += ModelCatalogs.reranker.fileName
        storage.partial[ModelCatalogs.small.file.fileName] = 100

        val progress = install(
            ModelCatalogs.small,
            ModelCatalogs.reranker,
            missingOf(ModelCatalogs.small)
        ).toList()

        assertEquals(emptyList(), downloader.calls)

        assertEquals(
            InstallProgress.Installed,
            progress.last()
        )
    }

    @Test
    fun `too little disk says how much to free, before downloading anything`() = runTest {
        storage.freeSpace = 1_000

        val progress = install(
            ModelCatalogs.medium,
            ModelCatalogs.reranker,
            missingOf(ModelCatalogs.medium)
        ).toList()

        val needed = 240L + 500_000_000L - 1_000L

        assertEquals(
            listOf(
                InstallProgress.Failed(ModelError.NotEnoughDisk(needed))
            ),
            progress
        )

        assertEquals(emptyList(), downloader.calls)
    }

    @Test
    fun `a network failure stops before the model, keeping the reranker's bytes`() = runTest {
        downloader.failing += ModelCatalogs.reranker.fileName

        val progress = install(
            ModelCatalogs.medium,
            ModelCatalogs.reranker,
            missingOf(ModelCatalogs.medium)
        ).toList()

        assertEquals(
            InstallProgress.Failed(ModelError.Network),
            progress.last()
        )

        assertEquals(
            20L,
            storage.partial[ModelCatalogs.reranker.fileName]
        )

        assertEquals(
            listOf("reranker.gguf" to 0L),
            downloader.calls
        )
    }

    @Test
    fun `a damaged file fails its check and nothing is installed`() = runTest {
        storage.installed += ModelCatalogs.reranker.fileName
        storage.corrupted += ModelCatalogs.small.file.fileName

        val progress = install(
            ModelCatalogs.small,
            ModelCatalogs.reranker,
            missingOf(ModelCatalogs.small)
        ).toList()

        assertEquals(
            listOf(
                InstallProgress.Verifying,
                InstallProgress.Failed(ModelError.ChecksumMismatch)
            ),
            progress.takeLast(2)
        )

        assertEquals(setOf("reranker.gguf"), storage.installed)
    }

    @Test
    fun `a resumed installation counts the files it began with, installed ones as done`() = runTest {
        storage.installed += ModelCatalogs.reranker.fileName
        storage.partial[ModelCatalogs.small.file.fileName] = 60

        val progress = install(
            ModelCatalogs.small,
            ModelCatalogs.reranker,
            listOf(ModelCatalogs.reranker, ModelCatalogs.small.file)
        ).toList()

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
    private suspend fun missingOf(model: ChatModel): List<ModelFile> =
        ModelFiles.missing(storage, model, ModelCatalogs.reranker)
}
