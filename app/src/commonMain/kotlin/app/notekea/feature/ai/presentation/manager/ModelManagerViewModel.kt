package app.notekea.feature.ai.presentation.manager

import app.notekea.core.common.Outcome
import app.notekea.core.download.domain.DownloadStorage
import app.notekea.core.llm.domain.ModelSize
import app.notekea.core.ui.mvi.BaseViewModel
import app.notekea.feature.ai.domain.ActiveModelStore
import app.notekea.feature.ai.domain.DeleteModelUseCase
import app.notekea.feature.ai.domain.HardwareProbe
import app.notekea.feature.ai.domain.ModelCatalog
import app.notekea.feature.ai.domain.ModelCatalogSource
import app.notekea.feature.ai.domain.ModelInstaller
import app.notekea.feature.ai.domain.RecommendModelUseCase

class ModelManagerViewModel(
    private val catalogSource: ModelCatalogSource,
    private val hardwareProbe: HardwareProbe,
    private val storage: DownloadStorage,
    private val activeModelStore: ActiveModelStore,
    private val installer: ModelInstaller,
    private val recommendModel: RecommendModelUseCase,
    private val deleteModel: DeleteModelUseCase
) : BaseViewModel<ModelManagerState, ModelManagerIntent, Nothing>(ModelManagerState()) {

    private var loadedCatalog: ModelCatalog? = null

    init {
        launchGuarded(::onLoadError) { load() }

        launchGuarded(::onLoadError) {
            activeModelStore.observe().collect { active ->
                reduce { it.copy(active = active) }
            }
        }

        launchGuarded(::onLoadError) {
            installer.session.collect { session ->
                val finished = session == null && state.value.session != null
                reduce { it.copy(session = session) }
                if (finished) load()
            }
        }
    }

    override fun handleIntent(intent: ModelManagerIntent) {
        when (intent) {
            is ModelManagerIntent.OnInstall -> {
                modelOf(intent.size)?.let { installer.start(it) }
            }

            ModelManagerIntent.OnPause -> {
                installer.pause()
            }

            ModelManagerIntent.OnCancel -> {
                installer.cancel()
            }

            is ModelManagerIntent.OnUse -> {
                reduce { it.copy(hasChangeFailed = false) }

                launchGuarded(::onChangeError) {
                    activeModelStore.save(intent.size)
                }
            }

            is ModelManagerIntent.OnDeleteAsk -> {
                reduce { it.copy(pendingDelete = intent.size) }
            }

            ModelManagerIntent.OnDeleteConfirm -> {
                deletePending()
            }

            ModelManagerIntent.OnDeleteDismiss -> {
                reduce { it.copy(pendingDelete = null) }
            }

            ModelManagerIntent.OnPowerfulToggle -> {
                reduce { it.copy(isPowerfulShown = !it.isPowerfulShown) }
            }

            ModelManagerIntent.OnOtherSizesToggle -> {
                reduce { it.copy(isOtherSizesShown = !it.isOtherSizesShown) }
            }
        }
    }

    private suspend fun load() {
        val catalog = catalogSource.load()
        val hardware = hardwareProbe.probe()

        val rows = catalog.models.map { model ->
            ModelRow(
                model.size,
                model.name,
                model.file.sizeBytes,
                storage.isInstalled(model.file),
                model.fits(hardware),
                model.minimumMemoryGb,
                model.isTested,
                model.runsOnGpu(hardware)
            )
        }

        loadedCatalog = catalog
        val rerankerInstalled = storage.isInstalled(catalog.reranker)

        reduce {
            it.copy(
                false,
                memoryGb = hardware.memoryGb,
                leastMemoryGb = catalog.leastMemoryGb,
                models = rows,
                recommended = recommendModel(catalog, hardware)?.size,
                rerankerBytes = catalog.reranker.sizeBytes,
                isRerankerInstalled = rerankerInstalled,
                folder = storage.folder
            )
        }
    }

    private fun deletePending() {
        val size = state.value.pendingDelete ?: return

        reduce { it.copy(pendingDelete = null, hasChangeFailed = false) }

        launchGuarded(::onChangeError) {
            // While another size installs, deleting the last model must not take the reranker, which that download
            // skipped.
            val isInstalling = installer.session.value != null
            val deleted = deleteModel(size, isInstalling)
            reduce { it.copy(hasChangeFailed = deleted is Outcome.Failure) }
            load()
        }
    }

    private fun modelOf(size: ModelSize) = loadedCatalog?.modelOf(size)

    private fun onLoadError(throwable: Throwable) {
        logger.e(throwable) { UNEXPECTED_ERROR_MESSAGE }
        reduce { it.copy(false, true) }
    }

    private fun onChangeError(throwable: Throwable) {
        logger.e(throwable) { UNEXPECTED_ERROR_MESSAGE }
        reduce { it.copy(hasChangeFailed = true) }
    }

    private companion object {
        const val UNEXPECTED_ERROR_MESSAGE = "Unexpected error in the model manager"
    }
}
