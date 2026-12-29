package app.notekea.ai.domain

import app.notekea.core.download.domain.DownloadFile
import app.notekea.core.llm.domain.ModelSize

/** The tested chat [models], smallest first, and the [reranker] downloaded with whichever is chosen. */
data class ModelCatalog(
    val models: List<ChatModel>,
    val reranker: DownloadFile
) {
    fun modelOf(size: ModelSize): ChatModel? = models.firstOrNull { it.size == size }
}
