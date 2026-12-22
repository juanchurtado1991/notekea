package app.notekea.ai.presentation

import app.notekea.ai.domain.ActiveModelStore
import app.notekea.ai.domain.DeleteModelUseCase
import app.notekea.ai.domain.HardwareProbe
import app.notekea.ai.domain.ModelCatalog
import app.notekea.ai.domain.ModelCatalogSource
import app.notekea.ai.domain.ModelInstaller
import app.notekea.ai.domain.ModelSize
import app.notekea.ai.domain.ModelStorage
import app.notekea.ai.domain.RecommendModelUseCase
import app.notekea.core.platform.domain.PlatformConventions
import app.notekea.core.platform.domain.stacksAlertButtons
import app.notekea.core.presentation.BaseViewModel

/**
 * Settings → AI model: reads the catalog and this computer once, recommends a size, and follows the
 * model in use and the installation, which runs in [ModelInstaller] and so goes on when Settings closes.
 */
class ModelManagerViewModel(
    private val catalogSource: ModelCatalogSource,
    private val hardwareProbe: HardwareProbe,
    private val storage: ModelStorage,
    private val activeModelStore: ActiveModelStore,
    private val installer: ModelInstaller,
    private val recommendModel: RecommendModelUseCase,
    private val deleteModel: DeleteModelUseCase,
    platformConventions: PlatformConventions
) : BaseViewModel<ModelManagerState, ModelManagerIntent, Nothing>(
        ModelManagerState(
            buttonOrder = platformConventions.dialogButtonOrder,
            stacksAlertButtons = platformConventions.stacksAlertButtons
        )
    ) {

    /** The catalog once read, to find a size's files; the state keeps only what the screen shows. */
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
                if (finished) refreshInstalled()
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
                model.isTested
            )
        }

        loadedCatalog = catalog
        val rerankerInstalled = storage.isInstalled(catalog.reranker)

        reduce {
            it.copy(
                false,
                memoryGb = hardware.memoryGb,
                models = rows,
                recommended = recommendModel(catalog, hardware).size,
                rerankerBytes = catalog.reranker.sizeBytes,
                isRerankerInstalled = rerankerInstalled,
                folder = storage.folder
            )
        }
    }

    private suspend fun refreshInstalled() {
        val catalog = loadedCatalog ?: return

        val installed = catalog.models.associate {
            it.size to storage.isInstalled(it.file)
        }

        val rerankerInstalled = storage.isInstalled(catalog.reranker)

        reduce { state ->
            state.copy(
                models = state.models.map { it.copy(isInstalled = installed[it.size] == true) },
                isRerankerInstalled = rerankerInstalled
            )
        }
    }

    private fun deletePending() {
        val size = state.value.pendingDelete ?: return

        reduce { it.copy(pendingDelete = null, hasChangeFailed = false) }

        launchGuarded(::onChangeError) {
            // Review 2026-12-11: deleting the last model during another size's download took the reranker, which
            // that download had skipped as installed, and it finished without one.
            val isInstalling = installer.session.value != null
            deleteModel(size, isInstalling)
            refreshInstalled()
        }
    }

    private fun modelOf(size: ModelSize) = loadedCatalog?.models?.firstOrNull { it.size == size }

    private fun onLoadError(throwable: Throwable) {
        logger.e(throwable) { UNEXPECTED_ERROR_MESSAGE }
        reduce { it.copy(false, true) }
    }

    // A model that could not be put in use or deleted leaves the list as it was: only the change is said failed.
    private fun onChangeError(throwable: Throwable) {
        logger.e(throwable) { UNEXPECTED_ERROR_MESSAGE }
        reduce { it.copy(hasChangeFailed = true) }
    }

    private companion object {
        const val UNEXPECTED_ERROR_MESSAGE = "Unexpected error in the model manager"
    }
}
