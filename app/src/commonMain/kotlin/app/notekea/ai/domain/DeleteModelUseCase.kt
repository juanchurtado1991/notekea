package app.notekea.ai.domain

import kotlinx.coroutines.flow.first

/**
 * Deletes a chat model's files, installed or partly downloaded: the model of that size is no longer the one in use,
 * and the reranker goes with the last chat model ([ModelFiles.isRerankerServing]). A cancelled installation
 * [keepsInstalledReranker], so trying again does not download it twice; its unfinished bytes go either way.
 */
class DeleteModelUseCase(
    private val storage: ModelStorage,
    private val activeModelStore: ActiveModelStore,
    private val catalogSource: ModelCatalogSource
) {
    suspend operator fun invoke(size: ModelSize, keepsInstalledReranker: Boolean = false) {
        val catalog = catalogSource.load()

        catalog
            .models
            .firstOrNull { it.size == size }
            ?.let { storage.delete(file = it.file) }

        if (activeModelStore.observe().first() == size) activeModelStore.save(size = null)

        val isServing = ModelFiles.isRerankerServing(storage = storage, catalog = catalog)
        val isFinished = storage.isInstalled(file = catalog.reranker)
        val isKept = isFinished && (keepsInstalledReranker || isServing)

        if (!isKept) storage.delete(file = catalog.reranker)
    }
}
