package app.notekea.feature.ai.data

import app.notekea.core.common.Outcome
import app.notekea.core.download.data.DownloadFolder
import app.notekea.core.download.domain.DownloadStorage
import app.notekea.core.llm.domain.LlmError
import app.notekea.feature.ai.domain.ActiveModelStore
import app.notekea.feature.ai.domain.ChatModel
import app.notekea.feature.ai.domain.HardwareProbe
import app.notekea.feature.ai.domain.ModelCatalog
import app.notekea.feature.ai.domain.ModelCatalogSource
import app.notekea.feature.ai.domain.ModelFiles
import app.notekea.feature.ai.domain.ModelSetup
import app.notekea.feature.ai.domain.ModelSetupSource
import app.notekea.feature.ai.domain.RecommendModelUseCase
import kotlinx.coroutines.flow.first

class InstalledModelSetupSource(
    private val activeModelStore: ActiveModelStore,
    private val catalogSource: ModelCatalogSource,
    private val storage: DownloadStorage,
    private val hardwareProbe: HardwareProbe,
    private val folder: DownloadFolder,
    private val recommendModel: RecommendModelUseCase
) : ModelSetupSource {
    override suspend fun current(): Outcome<ModelSetup, LlmError> {
        val catalog = catalogSource.load()
        val hardware = hardwareProbe.probe()
        val model = installedModel(catalog)

        if (model == null || !model.fits(hardware)) {
            val canRunAny = recommendModel(catalog, hardware) != null

            return Outcome.Failure(
                when {
                    !canRunAny -> LlmError.NotEnoughMemory
                    model == null -> LlmError.NoModel
                    else -> LlmError.ModelTooLarge
                }
            )
        }

        return Outcome.Success(
            ModelSetup.of(
                model,
                hardware,
                folder.installed(model.file).toString(),
                folder.installed(catalog.reranker).toString()
            )
        )
    }

    private suspend fun installedModel(catalog: ModelCatalog): ChatModel? = activeModelStore
        .observe()
        .first()
        ?.let { catalog.modelOf(it) }
        ?.takeIf { ModelFiles.missing(storage, it, catalog.reranker).isEmpty() }
}
