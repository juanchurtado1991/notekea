package app.notekea.ai.data

import app.notekea.ai.domain.ChatModel
import app.notekea.ai.domain.ModelCatalog
import app.notekea.core.download.domain.DownloadFile
import app.notekea.core.llm.domain.ModelSize

fun ModelCatalogJson.toDomain(): ModelCatalog = ModelCatalog(
    models.mapNotNull { it.toDomain() }.sortedBy { it.size },
    reranker.toDomain()
)

fun ChatModelJson.toDomain(): ChatModel? = ModelSize.fromId(size)?.let {
    ChatModel(
        it,
        name,
        file.toDomain(),
        minimumMemoryGb,
        minimumMemoryWithGpuGb,
        minimumVideoMemoryGb,
        isTested
    )
}

fun ModelFileJson.toDomain(): DownloadFile = DownloadFile(
    fileName,
    url,
    sizeBytes,
    sha256.lowercase()
)
