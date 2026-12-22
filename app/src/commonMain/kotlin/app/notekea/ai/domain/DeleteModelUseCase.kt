package app.notekea.ai.domain

import kotlinx.coroutines.flow.first

/**
 * Deletes a chat model's files, installed or partial; the reranker goes with the last chat model. A cancelled
 * installation [keepsInstalledReranker], so trying again does not download it twice.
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
            ?.let { storage.delete(it.file) }

        if (activeModelStore.observe().first() == size) activeModelStore.save(null)

        val isServing = ModelFiles.isRerankerServing(storage, catalog)
        val isFinished = storage.isInstalled(catalog.reranker)
        val isKept = isFinished && (keepsInstalledReranker || isServing)

        if (!isKept) storage.delete(catalog.reranker)
    }
}
