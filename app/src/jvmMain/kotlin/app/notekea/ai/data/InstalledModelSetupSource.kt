package app.notekea.ai.data

import app.notekea.ai.domain.ActiveModelStore
import app.notekea.ai.domain.HardwareProbe
import app.notekea.ai.domain.ModelCatalogSource
import app.notekea.ai.domain.ModelFiles
import app.notekea.ai.domain.ModelSetup
import app.notekea.ai.domain.ModelSetupSource
import app.notekea.core.domain.Outcome
import app.notekea.core.download.data.DownloadFolder
import app.notekea.core.download.domain.DownloadStorage
import app.notekea.core.llm.domain.LlmError
import kotlinx.coroutines.flow.first

/** [ModelSetupSource] on what the model manager installed: the size in use, its file and the reranker's in [folder]. */
class InstalledModelSetupSource(
    private val activeModelStore: ActiveModelStore,
    private val catalogSource: ModelCatalogSource,
    private val storage: DownloadStorage,
    private val hardwareProbe: HardwareProbe,
    private val folder: DownloadFolder
) : ModelSetupSource {
    override suspend fun current(): Outcome<ModelSetup, LlmError> {
        val size = activeModelStore.observe().first() ?: return Outcome.Failure(LlmError.NoModel)

        val catalog = catalogSource.load()

        val model = catalog.modelOf(size)
            ?: return Outcome.Failure(LlmError.NoModel)

        val isInstalled = ModelFiles
            .missing(storage, model, catalog.reranker)
            .isEmpty()

        if (!isInstalled) return Outcome.Failure(LlmError.NoModel)

        val hardware = hardwareProbe.probe()
        val fits = model.fits(hardware)
        if (!fits) return Outcome.Failure(LlmError.NotEnoughMemory)

        return Outcome.Success(
            ModelSetup.of(
                model,
                hardware,
                folder.installed(model.file).toString(),
                folder.installed(catalog.reranker).toString()
            )
        )
    }
}
