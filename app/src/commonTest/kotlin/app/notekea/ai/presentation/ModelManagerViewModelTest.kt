package app.notekea.ai.presentation

import app.notekea.ai.domain.DeleteModelUseCase
import app.notekea.ai.domain.FakeActiveModelStore
import app.notekea.ai.domain.FakeHardwareProbe
import app.notekea.ai.domain.FakeModelCatalogSource
import app.notekea.ai.domain.FakeModelInstaller
import app.notekea.ai.domain.FakeModelStorage
import app.notekea.ai.domain.Hardware
import app.notekea.ai.domain.InstallProgress
import app.notekea.ai.domain.InstallSession
import app.notekea.ai.domain.ModelCatalogs
import app.notekea.ai.domain.ModelSize
import app.notekea.ai.domain.RecommendModelUseCase
import app.notekea.core.presentation.ViewModelTestBase
import app.notekea.core.presentation.designsystem.preview.PreviewPlatformConventions
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

/** Settings → AI model: the recommended size first, then what the person does with each size. */
@OptIn(ExperimentalCoroutinesApi::class)
class ModelManagerViewModelTest : ViewModelTestBase() {
    private val storage = FakeModelStorage()
    private val hardware = FakeHardwareProbe()
    private val activeModelStore = FakeActiveModelStore()
    private val installer = FakeModelInstaller()

    private fun viewModel() = ModelManagerViewModel(
        catalogSource = FakeModelCatalogSource(),
        hardwareProbe = hardware,
        storage = storage,
        activeModelStore = activeModelStore,
        installer = installer,
        recommendModel = RecommendModelUseCase(),
        deleteModel = DeleteModelUseCase(
            storage = storage,
            activeModelStore = activeModelStore,
            catalogSource = FakeModelCatalogSource()
        ),
        platformConventions = PreviewPlatformConventions.linux
    )

    @Test
    fun `a 16 GB computer is shown Medium first, with what Large lacks`() = runTest(
        context = testDispatcher
    ) {
        val viewModel = viewModel()
        val loading = viewModel.state.value.isLoading
        advanceUntilIdle()
        val state = viewModel.state.value

        assertEquals(expected = true, actual = loading)

        assertEquals(
            expected = ModelSize.STANDARD to ModelSize.STANDARD,
            actual = state.recommended to state.featured
        )

        assertEquals(
            expected = listOf(true, true, false),
            actual = state.models.map { it.fits }
        )

        assertEquals(
            expected = ModelStatus.NotInstalled,
            actual = state.statusOf(size = ModelSize.STANDARD)
        )
    }

    @Test
    fun `the model in use is shown first, even when another size is recommended`() = runTest(
        context = testDispatcher
    ) {
        storage.installed += ModelCatalogs.small.file.fileName
        activeModelStore.kept.value = ModelSize.COMPACT

        hardware.hardware = Hardware(memoryGb = 32, videoMemoryGb = null)

        val viewModel = viewModel()
        advanceUntilIdle()

        val state = viewModel.state.value

        assertEquals(
            expected = ModelSize.LARGE to ModelSize.COMPACT,
            actual = state.recommended to state.featured
        )

        assertEquals(
            expected = ModelStatus.InUse,
            actual = state.statusOf(size = ModelSize.COMPACT)
        )
    }

    @Test
    fun `download, pause, resume and cancel go to the installer`() = runTest(
        context = testDispatcher
    ) {
        val viewModel = viewModel()
        advanceUntilIdle()

        viewModel.onIntent(intent = ModelManagerIntent.OnInstall(size = ModelSize.STANDARD))
        viewModel.onIntent(intent = ModelManagerIntent.OnPause)
        viewModel.onIntent(intent = ModelManagerIntent.OnInstall(size = ModelSize.STANDARD))
        viewModel.onIntent(intent = ModelManagerIntent.OnCancel)

        assertEquals(
            expected = listOf(ModelSize.STANDARD, ModelSize.STANDARD),
            actual = installer.started
        )

        assertEquals(
            expected = 1 to 1,
            actual = installer.pauses to installer.cancels
        )
    }

    @Test
    fun `while one size installs, the others wait, and its end shows it downloaded`() = runTest(
        context = testDispatcher
    ) {
        val viewModel = viewModel()
        advanceUntilIdle()

        installer.current.value = InstallSession(
            size = ModelSize.STANDARD,
            progress = InstallProgress.Downloading(doneBytes = 10, totalBytes = 240)
        )

        advanceUntilIdle()

        val during = ModelSize.entries.map { viewModel.state.value.statusOf(size = it) }

        storage.installed += ModelCatalogs.medium.file.fileName
        storage.installed += ModelCatalogs.reranker.fileName
        installer.current.value = null
        advanceUntilIdle()

        assertEquals(
            expected = listOf(
                ModelStatus.Waiting,
                ModelStatus.Installing(
                    progress = InstallProgress.Downloading(doneBytes = 10, totalBytes = 240),
                    isPaused = false
                ),
                ModelStatus.Waiting,
                ModelStatus.Waiting
            ),
            actual = during
        )

        assertEquals(
            expected = ModelStatus.Installed,
            actual = viewModel.state.value.statusOf(size = ModelSize.STANDARD)
        )

        assertEquals(expected = true, actual = viewModel.state.value.isRerankerInstalled)
    }

    @Test
    fun `deleting the model in use asks first, then frees it and leaves none in use`() = runTest(
        context = testDispatcher
    ) {
        storage.installed += ModelCatalogs.medium.file.fileName
        activeModelStore.kept.value = ModelSize.STANDARD
        val viewModel = viewModel()
        advanceUntilIdle()

        viewModel.onIntent(intent = ModelManagerIntent.OnDeleteAsk(size = ModelSize.STANDARD))
        val asked = viewModel.state.value.pendingDelete
        viewModel.onIntent(intent = ModelManagerIntent.OnDeleteConfirm)
        advanceUntilIdle()

        assertEquals(expected = ModelSize.STANDARD, actual = asked)

        assertEquals(
            expected = listOf("standard.gguf", "reranker.gguf"),
            actual = storage.deleted
        )

        assertEquals(
            expected = null to null,
            actual =
            activeModelStore.kept.value to viewModel.state.value.pendingDelete
        )

        assertEquals(
            expected = ModelStatus.NotInstalled,
            actual = viewModel.state.value.statusOf(size = ModelSize.STANDARD)
        )
    }

    @Test
    fun `dismissing the question deletes nothing, and Use switches the model`() = runTest(
        context = testDispatcher
    ) {
        storage.installed += ModelCatalogs.small.file.fileName
        val viewModel = viewModel()
        advanceUntilIdle()
        viewModel.onIntent(intent = ModelManagerIntent.OnDeleteAsk(size = ModelSize.COMPACT))
        viewModel.onIntent(intent = ModelManagerIntent.OnDeleteDismiss)
        viewModel.onIntent(intent = ModelManagerIntent.OnUse(size = ModelSize.COMPACT))
        viewModel.onIntent(intent = ModelManagerIntent.OnOtherSizesToggle)
        advanceUntilIdle()
        assertEquals(expected = emptyList(), actual = storage.deleted)
        assertEquals(expected = ModelSize.COMPACT, actual = activeModelStore.kept.value)
        assertEquals(expected = true, actual = viewModel.state.value.isOtherSizesShown)
    }

    @Test
    fun `the reranker stays while another chat model is installed`() = runTest(
        context = testDispatcher
    ) {
        storage.installed +=
            listOf(
                ModelCatalogs.small.file.fileName,
                ModelCatalogs.medium.file.fileName,
                "reranker.gguf"
            )

        val viewModel = viewModel()
        advanceUntilIdle()

        viewModel.onIntent(intent = ModelManagerIntent.OnDeleteAsk(size = ModelSize.STANDARD))
        viewModel.onIntent(intent = ModelManagerIntent.OnDeleteConfirm)
        advanceUntilIdle()

        assertEquals(expected = listOf("standard.gguf"), actual = storage.deleted)
    }

    // The code review of 2026-12-20: a Use that failed turned the whole screen into "could not be read".
    @Test
    fun `a model that cannot be put in use leaves the models shown and says the change failed`() =
        runTest(
            context = testDispatcher
        ) {
            storage.installed += ModelCatalogs.small.file.fileName
            activeModelStore.isRefusing = true

            val viewModel = viewModel()
            advanceUntilIdle()
            viewModel.onIntent(intent = ModelManagerIntent.OnUse(size = ModelSize.COMPACT))
            advanceUntilIdle()
            val state = viewModel.state.value

            assertEquals(
                expected = listOf(false, true, 3),
                actual = listOf(state.hasLoadFailed, state.hasChangeFailed, state.models.size)
            )
        }

    // Review 2026-12-11: the download in progress had skipped the installed reranker and finished without one.
    @Test
    fun `deleting the last model while another size installs keeps the reranker`() = runTest(
        context = testDispatcher
    ) {
        storage.installed += listOf(ModelCatalogs.small.file.fileName, "reranker.gguf")

        installer.current.value = InstallSession(
            size = ModelSize.STANDARD,
            progress = InstallProgress.Downloading(doneBytes = 10, totalBytes = 240)
        )

        val viewModel = viewModel()
        advanceUntilIdle()

        viewModel.onIntent(intent = ModelManagerIntent.OnDeleteAsk(size = ModelSize.COMPACT))
        viewModel.onIntent(intent = ModelManagerIntent.OnDeleteConfirm)
        advanceUntilIdle()

        assertEquals(expected = listOf("compact.gguf"), actual = storage.deleted)
    }
}
