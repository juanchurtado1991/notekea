package app.notekea.feature.ai.presentation.manager

import app.notekea.core.download.domain.FakeDownloadStorage
import app.notekea.core.download.domain.InstallProgress
import app.notekea.core.download.domain.InstallSession
import app.notekea.core.llm.domain.ModelSize
import app.notekea.core.ui.mvi.ViewModelTestBase
import app.notekea.feature.ai.domain.FakeActiveModelStore
import app.notekea.feature.ai.domain.FakeHardwareProbe
import app.notekea.feature.ai.domain.FakeModelInstaller
import app.notekea.feature.ai.domain.Hardware
import app.notekea.feature.ai.domain.ModelCatalogs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest

@OptIn(ExperimentalCoroutinesApi::class)
class ModelManagerViewModelTest : ViewModelTestBase() {
    private val storage = FakeDownloadStorage()
    private val hardware = FakeHardwareProbe()
    private val activeModelStore = FakeActiveModelStore()
    private val installer = FakeModelInstaller()

    private fun viewModel() = modelManagerViewModel(storage, activeModelStore, installer, hardware)

    @Test
    fun `a 16 GB computer is shown Medium first, with what Large lacks`() = runTest(testDispatcher) {
        val viewModel = viewModel()
        val loading = viewModel.state.value.isLoading
        advanceUntilIdle()
        val state = viewModel.state.value

        assertEquals(true, loading)

        assertEquals(ModelSize.STANDARD to ModelSize.STANDARD, state.recommended to state.featured)

        assertEquals(listOf(true, true, false), state.models.map { it.fits })

        assertEquals(ModelStatus.NotInstalled, state.statusOf(ModelSize.STANDARD))
    }

    @Test
    fun `the model in use is shown first, even when another size is recommended`() = runTest(testDispatcher) {
        storage.installed += listOf(ModelCatalogs.small.file.fileName, ModelCatalogs.reranker.fileName)
        activeModelStore.kept.value = ModelSize.COMPACT

        hardware.hardware = Hardware(32, null)

        val viewModel = viewModel()
        advanceUntilIdle()

        val state = viewModel.state.value

        assertEquals(ModelSize.LARGE to ModelSize.COMPACT, state.recommended to state.featured)

        assertEquals(ModelStatus.InUse, state.statusOf(ModelSize.COMPACT))
    }

    @Test
    fun `a computer no size fits is recommended none, and shows none first`() = runTest(testDispatcher) {
        hardware.hardware = Hardware(4, null)
        val viewModel = viewModel()
        advanceUntilIdle()
        val state = viewModel.state.value

        assertEquals(
            listOf<Any?>(null, null, false, 8, 4),
            listOf(state.recommended, state.featured, state.isAnyFitting, state.leastMemoryGb, state.memoryGb)
        )
    }

    @Test
    fun `a size is on the processor with no graphics card found, and on the GPU of a card or a Mac`() =
        runTest(testDispatcher) {
            val onGpu = listOf(Hardware(16, null), Hardware(16, 8), Hardware(16, null, true)).map {
                hardware.hardware = it
                val viewModel = viewModel()
                advanceUntilIdle()
                viewModel.state.value
                    .rowOf(ModelSize.STANDARD)
                    ?.runsOnGpu
            }

            assertEquals(listOf<Boolean?>(false, true, true), onGpu)
        }

    @Test
    fun `a download counts the search model until it is here`() = runTest(testDispatcher) {
        val before = viewModel()
        advanceUntilIdle()
        storage.installed += ModelCatalogs.reranker.fileName
        val after = viewModel()
        advanceUntilIdle()

        val bytes = listOf(before, after).map { viewModel ->
            val state = viewModel.state.value
            state.rowOf(ModelSize.STANDARD)?.let { state.downloadBytesOf(it) }
        }

        assertEquals(listOf<Long?>(240, 200), bytes)
    }

    @Test
    fun `download, pause, resume and cancel go to the installer`() = runTest(testDispatcher) {
        val viewModel = viewModel()
        advanceUntilIdle()

        viewModel.onIntent(ModelManagerIntent.OnInstall(ModelSize.STANDARD))
        viewModel.onIntent(ModelManagerIntent.OnPause)
        viewModel.onIntent(ModelManagerIntent.OnInstall(ModelSize.STANDARD))
        viewModel.onIntent(ModelManagerIntent.OnCancel)

        assertEquals(listOf(ModelSize.STANDARD, ModelSize.STANDARD), installer.started)

        assertEquals(1 to 1, installer.pauses to installer.cancels)
    }

    @Test
    fun `while one size installs, the others wait, and its end shows it downloaded`() = runTest(testDispatcher) {
        val viewModel = viewModel()
        advanceUntilIdle()

        installer.current.value = InstallSession(ModelSize.STANDARD, InstallProgress.Downloading(10, 240))

        advanceUntilIdle()

        val during = ModelSize.entries.map { viewModel.state.value.statusOf(it) }

        storage.installed += ModelCatalogs.medium.file.fileName
        storage.installed += ModelCatalogs.reranker.fileName
        installer.current.value = null
        advanceUntilIdle()

        assertEquals(
            listOf(
                ModelStatus.Waiting,
                ModelStatus.Installing(InstallProgress.Downloading(10, 240), false),
                ModelStatus.Waiting,
                ModelStatus.Waiting
            ),
            during
        )

        assertEquals(ModelStatus.Installed, viewModel.state.value.statusOf(ModelSize.STANDARD))

        assertEquals(true, viewModel.state.value.isRerankerInstalled)
    }

    @Test
    fun `deleting the model in use asks first, then frees it and leaves none in use`() = runTest(testDispatcher) {
        storage.installed += ModelCatalogs.medium.file.fileName
        activeModelStore.kept.value = ModelSize.STANDARD
        val viewModel = viewModel()
        advanceUntilIdle()

        viewModel.onIntent(ModelManagerIntent.OnDeleteAsk(ModelSize.STANDARD))
        val asked = viewModel.state.value.pendingDelete
        viewModel.onIntent(ModelManagerIntent.OnDeleteConfirm)
        advanceUntilIdle()

        assertEquals(ModelSize.STANDARD, asked)

        assertEquals(listOf("standard.gguf", "reranker.gguf"), storage.deleted)

        assertEquals(null to null, activeModelStore.kept.value to viewModel.state.value.pendingDelete)

        assertEquals(ModelStatus.NotInstalled, viewModel.state.value.statusOf(ModelSize.STANDARD))
    }

    @Test
    fun `a model that cannot be deleted says the change failed`() = runTest(testDispatcher) {
        storage.installed += ModelCatalogs.medium.file.fileName
        storage.locked += ModelCatalogs.medium.file.fileName
        val viewModel = viewModel()
        advanceUntilIdle()

        viewModel.onIntent(ModelManagerIntent.OnDeleteAsk(ModelSize.STANDARD))
        viewModel.onIntent(ModelManagerIntent.OnDeleteConfirm)
        advanceUntilIdle()

        assertTrue(viewModel.state.value.hasChangeFailed)
    }

    @Test
    fun `dismissing the question deletes nothing, and Use switches the model`() = runTest(testDispatcher) {
        storage.installed += ModelCatalogs.small.file.fileName
        val viewModel = viewModel()
        advanceUntilIdle()
        viewModel.onIntent(ModelManagerIntent.OnDeleteAsk(ModelSize.COMPACT))
        viewModel.onIntent(ModelManagerIntent.OnDeleteDismiss)
        viewModel.onIntent(ModelManagerIntent.OnUse(ModelSize.COMPACT))
        viewModel.onIntent(ModelManagerIntent.OnOtherSizesToggle)
        advanceUntilIdle()
        assertEquals(emptyList(), storage.deleted)
        assertEquals(ModelSize.COMPACT, activeModelStore.kept.value)
        assertEquals(true, viewModel.state.value.isOtherSizesShown)
    }

    @Test
    fun `the reranker stays while another chat model is installed`() = runTest(testDispatcher) {
        storage.installed +=
            listOf(
                ModelCatalogs.small.file.fileName,
                ModelCatalogs.medium.file.fileName,
                "reranker.gguf"
            )

        val viewModel = viewModel()
        advanceUntilIdle()

        viewModel.onIntent(ModelManagerIntent.OnDeleteAsk(ModelSize.STANDARD))
        viewModel.onIntent(ModelManagerIntent.OnDeleteConfirm)
        advanceUntilIdle()

        assertEquals(listOf("standard.gguf"), storage.deleted)
    }

    @Test
    fun `a model that cannot be put in use leaves the models shown and says the change failed`() = runTest(
        testDispatcher
    ) {
        storage.installed += ModelCatalogs.small.file.fileName
        activeModelStore.isRefusing = true

        val viewModel = viewModel()
        advanceUntilIdle()
        viewModel.onIntent(ModelManagerIntent.OnUse(ModelSize.COMPACT))
        advanceUntilIdle()
        val state = viewModel.state.value

        assertEquals(listOf(false, true, 3), listOf(state.hasLoadFailed, state.hasChangeFailed, state.models.size))
    }

    @Test
    fun `deleting the last model while another size installs keeps the reranker`() = runTest(testDispatcher) {
        storage.installed += listOf(ModelCatalogs.small.file.fileName, "reranker.gguf")

        installer.current.value = InstallSession(ModelSize.STANDARD, InstallProgress.Downloading(10, 240))

        val viewModel = viewModel()
        advanceUntilIdle()

        viewModel.onIntent(ModelManagerIntent.OnDeleteAsk(ModelSize.COMPACT))
        viewModel.onIntent(ModelManagerIntent.OnDeleteConfirm)
        advanceUntilIdle()

        assertEquals(listOf("compact.gguf"), storage.deleted)
    }

    @Test
    fun `a model without its search part is not ready, and only that part is left to download`() =
        runTest(testDispatcher) {
            storage.installed += ModelCatalogs.medium.file.fileName
            activeModelStore.kept.value = ModelSize.STANDARD
            val viewModel = viewModel()
            advanceUntilIdle()
            val state = viewModel.state.value

            assertEquals(
                ModelStatus.Incomplete to 40L,
                state.statusOf(ModelSize.STANDARD) to state.rowOf(ModelSize.STANDARD)?.let { state.downloadBytesOf(it) }
            )
        }
}
