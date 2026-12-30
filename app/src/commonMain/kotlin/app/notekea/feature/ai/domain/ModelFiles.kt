package app.notekea.feature.ai.domain

import app.notekea.core.download.domain.DownloadFile
import app.notekea.core.download.domain.DownloadStorage

object ModelFiles {
    fun of(model: ChatModel, reranker: DownloadFile): List<DownloadFile> = listOf(reranker, model.file)

    suspend fun missing(
        storage: DownloadStorage,
        model: ChatModel,
        reranker: DownloadFile
    ): List<DownloadFile> = of(model = model, reranker = reranker).filterNot {
        storage.isInstalled(it)
    }

    suspend fun isRerankerServing(storage: DownloadStorage, catalog: ModelCatalog): Boolean = catalog
        .models
        .any { storage.isInstalled(it.file) }
}
