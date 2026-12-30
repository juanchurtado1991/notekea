package app.notekea.feature.ai.domain

import app.notekea.core.download.domain.DownloadFile
import app.notekea.core.llm.domain.ModelSize

data class ModelCatalog(val models: List<ChatModel>, val reranker: DownloadFile) {
    fun modelOf(size: ModelSize): ChatModel? = models.firstOrNull { it.size == size }
}
