package app.notekea.feature.ai.data

import kotlinx.coroutines.test.runCurrent
import app.notekea.feature.ai.domain.ModelCatalogSource
import app.notekea.feature.ai.domain.ModelCatalog
import app.notekea.core.common.FakeAppDispatchers
import app.notekea.core.common.FakeClock
import app.notekea.core.download.domain.DownloadError
import app.notekea.core.download.domain.DownloadFilesUseCase
import app.notekea.core.download.domain.FakeDownloadStorage
import app.notekea.core.download.domain.FakeFileDownloader
import app.notekea.core.download.domain.InstallProgress
import app.notekea.core.download.domain.InstallSession
import app.notekea.core.llm.domain.ModelSize
import app.notekea.feature.ai.domain.DeleteModelUseCase
import app.notekea.feature.ai.domain.FakeActiveModelStore
import app.notekea.feature.ai.domain.FakeModelCatalogSource
import app.notekea.feature.ai.domain.ModelCatalogs
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.time.Instant
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest

@OptIn(ExperimentalCoroutinesApi::class)
class CoroutineModelInstallerTest {
    private val testDispatcher = StandardTestDispatcher()
    private val storage = FakeDownloadStorage()
    private val downloader = FakeFileDownloader(storage)
    private val activeModelStore = FakeActiveModelStore()
    private var catalogWait: Job? = null

    private val catalogs = object : ModelCatalogSource by FakeModelCatalogSource() {
        override suspend fun load(): ModelCatalog {
            catalogWait?.join()
            return FakeModelCatalogSource().load()
        }
    }

    private val installer = CoroutineModelInstaller(
        DownloadFilesUseCase(storage, downloader),
        DeleteModelUseCase(
            storage,
            activeModelStore,
            FakeModelCatalogSource()
        ),
        catalogs,
        storage,
        activeModelStore,
        FakeAppDispatchers(testDispatcher),
        FakeClock(Instant.fromEpochMilliseconds(0))
    )

    @AfterTest
    fun tearDown() {
        installer.close()
    }

    @Test
    fun `an installed model becomes the one in use, and the installation ends`() = runTest(testDispatcher) {
        installer.start(ModelCatalogs.medium)
        advanceUntilIdle()
        assertEquals(ModelSize.STANDARD, activeModelStore.kept.value)
        assertNull(installer.session.value)
    }

    @Test
    fun `a paused installation keeps its bytes and resumes from them`() = runTest(testDispatcher) {
        storage.installed += ModelCatalogs.reranker.fileName
        downloader.held += ModelCatalogs.small.file.fileName
        installer.start(ModelCatalogs.small)
        advanceUntilIdle()
        installer.pause()
        advanceUntilIdle()
        val paused = installer.session.value
        downloader.held.clear()
        installer.start(ModelCatalogs.small)
        advanceUntilIdle()

        assertEquals(
            InstallSession(
                ModelSize.COMPACT,
                InstallProgress.Downloading(50, 100),
                true
            ),
            paused
        )

        assertEquals(listOf("compact.gguf" to 0L, "compact.gguf" to 50L), downloader.calls)

        assertEquals(ModelSize.COMPACT, activeModelStore.kept.value)
    }

    @Test
    fun `cancelling deletes what the model downloaded and ends the installation`() = runTest(testDispatcher) {
        storage.installed += ModelCatalogs.reranker.fileName
        downloader.held += ModelCatalogs.small.file.fileName
        installer.start(ModelCatalogs.small)
        advanceUntilIdle()
        installer.cancel()
        advanceUntilIdle()
        assertNull(installer.session.value)
        assertEquals(listOf("compact.gguf"), storage.deleted)
        assertNull(activeModelStore.kept.value)
    }

    @Test
    fun `giving up a download that failed deletes what it left`() = runTest(testDispatcher) {
        storage.installed += ModelCatalogs.reranker.fileName
        downloader.failing += ModelCatalogs.small.file.fileName
        installer.start(ModelCatalogs.small)
        advanceUntilIdle()

        installer.cancel()
        advanceUntilIdle()

        assertNull(installer.session.value)
        assertEquals(listOf("compact.gguf"), storage.deleted)
    }

    @Test
    fun `cancelling a download whose file cannot be deleted ends it, and another can start`() = runTest(
        testDispatcher
    ) {
        downloader.held += ModelCatalogs.small.file.fileName
        storage.locked += ModelCatalogs.small.file.fileName
        installer.start(ModelCatalogs.small)
        advanceUntilIdle()
        installer.cancel()
        advanceUntilIdle()
        val cancelled = installer.session.value
        installer.start(ModelCatalogs.medium)
        advanceUntilIdle()

        assertEquals(listOf(null, ModelSize.STANDARD), listOf(cancelled, activeModelStore.kept.value))
    }

    @Test
    fun `a failure stays on show until the next try`() = runTest(testDispatcher) {
        downloader.failing += ModelCatalogs.reranker.fileName
        installer.start(ModelCatalogs.small)
        advanceUntilIdle()
        val failed = installer.session.value?.progress
        downloader.failing.clear()
        installer.start(ModelCatalogs.small)
        advanceUntilIdle()

        assertEquals(InstallProgress.Failed(DownloadError.Network), failed)

        assertNull(installer.session.value)
    }

    @Test
    fun `a disk that cannot be written ends the installation failed`() = runTest(testDispatcher) {
        storage.isBroken = true
        installer.start(ModelCatalogs.small)
        advanceUntilIdle()

        assertEquals(InstallProgress.Failed(DownloadError.Storage), installer.session.value?.progress)
    }

    @Test
    fun `a disk error of an installation already replaced is not shown on the new one`() = runTest(testDispatcher) {
        val disk = Job()
        storage.diskWait = disk
        storage.isBroken = true
        installer.start(ModelCatalogs.small)
        advanceUntilIdle()

        val shown = mutableListOf<InstallProgress?>()
        backgroundScope.launch { installer.session.collect { shown += it?.progress } }
        storage.isBroken = false
        installer.start(ModelCatalogs.medium)
        advanceUntilIdle()
        disk.complete()
        advanceUntilIdle()

        assertEquals(emptyList(), shown.filterIsInstance<InstallProgress.Failed>())
        assertEquals(ModelSize.STANDARD, activeModelStore.kept.value)
    }

    @Test
    fun `a resumed installation keeps its total after the reranker finished`() = runTest(testDispatcher) {
        downloader.held += ModelCatalogs.small.file.fileName
        installer.start(ModelCatalogs.small)
        advanceUntilIdle()
        installer.pause()
        advanceUntilIdle()
        val paused = installer.session.value?.progress
        installer.start(ModelCatalogs.small)
        advanceUntilIdle()

        assertEquals(InstallProgress.Downloading(90, 140), paused)

        assertEquals(InstallProgress.Downloading(115, 140), installer.session.value?.progress)
    }

    @Test
    fun `cancelling while the reranker downloads deletes its bytes too, but never a finished reranker`() =
        runTest(testDispatcher) {
            downloader.held += ModelCatalogs.reranker.fileName
            installer.start(ModelCatalogs.small)
            advanceUntilIdle()
            installer.cancel()
            advanceUntilIdle()
            val firstCancel = storage.deleted.toList()
            storage.deleted.clear()
            downloader.held.clear()
            downloader.held += ModelCatalogs.small.file.fileName
            installer.start(ModelCatalogs.small)
            advanceUntilIdle()
            installer.cancel()
            advanceUntilIdle()

            assertEquals(listOf("compact.gguf", "reranker.gguf"), firstCancel)

            assertEquals(listOf("compact.gguf"), storage.deleted)

            assertEquals(setOf("reranker.gguf"), storage.installed)
        }

    @Test
    fun `cancelling the search part alone leaves the model that was here`() = runTest(testDispatcher) {
        storage.installed += ModelCatalogs.small.file.fileName
        downloader.held += ModelCatalogs.reranker.fileName
        installer.start(ModelCatalogs.small)
        advanceUntilIdle()
        installer.cancel()
        advanceUntilIdle()

        assertEquals(setOf(ModelCatalogs.small.file.fileName), storage.installed)
    }

    @Test
    fun `cancelling before it is known what is missing leaves the model that was here`() = runTest(testDispatcher) {
        val reading = Job()
        catalogWait = reading
        storage.installed += ModelCatalogs.small.file.fileName
        installer.start(ModelCatalogs.small)
        runCurrent()
        installer.cancel()
        runCurrent()
        reading.complete()
        advanceUntilIdle()

        assertEquals(emptyList(), storage.deleted)
        assertEquals(setOf(ModelCatalogs.small.file.fileName), storage.installed)
    }
}
