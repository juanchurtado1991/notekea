package app.notekea.ai.domain

import app.notekea.core.download.domain.DownloadFile
import app.notekea.core.download.domain.DownloadStorage

/**
 * The files a chat model needs: its own and the catalog's reranker, which only serves chat models. The one rule for
 * what an installation downloads, what makes a model ready and when the reranker may go.
 */
object ModelFiles {
    /** The files of [model], the reranker first, as an installation downloads them. */
    fun of(model: ChatModel, reranker: DownloadFile): List<DownloadFile> = listOf(reranker, model.file)

    suspend fun missing(
        storage: DownloadStorage,
        model: ChatModel,
        reranker: DownloadFile
    ): List<DownloadFile> = of(model = model, reranker = reranker).filterNot {
        storage.isInstalled(it)
    }

    /** Whether a chat model of [catalog] is installed, which the reranker is kept for. */
    suspend fun isRerankerServing(storage: DownloadStorage, catalog: ModelCatalog): Boolean = catalog
        .models
        .any { storage.isInstalled(it.file) }
}
