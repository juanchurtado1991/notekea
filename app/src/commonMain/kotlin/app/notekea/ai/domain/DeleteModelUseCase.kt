package app.notekea.ai.domain

import app.notekea.core.domain.Outcome
import app.notekea.core.download.domain.DownloadError
import app.notekea.core.download.domain.DownloadStorage
import app.notekea.core.llm.domain.ModelSize
import kotlinx.coroutines.flow.first

/**
 * Deletes a chat model's files, installed or partial; the reranker goes with the last chat model. A cancelled
 * installation [keepsInstalledReranker], so trying again does not download it twice. A model whose
 * file cannot be deleted stays as it was.
 */
class DeleteModelUseCase(
    private val storage: DownloadStorage,
    private val activeModelStore: ActiveModelStore,
    private val catalogSource: ModelCatalogSource
) {
    suspend operator fun invoke(
        size: ModelSize,
        keepsInstalledReranker: Boolean = false
    ): Outcome<Unit, DownloadError> {
        val catalog = catalogSource.load()

        val deleted = catalog.modelOf(size)?.let { storage.delete(it.file) }
        if (deleted is Outcome.Failure) return deleted

        if (activeModelStore.observe().first() == size) activeModelStore.save(null)

        val isServing = ModelFiles.isRerankerServing(storage, catalog)
        val isFinished = storage.isInstalled(catalog.reranker)
        val isKept = isFinished && (keepsInstalledReranker || isServing)

        return if (isKept) Outcome.Success(Unit) else storage.delete(catalog.reranker)
    }
}
