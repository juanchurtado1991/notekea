package app.notekea.ai.data

import app.notekea.ai.domain.ChatModel
import app.notekea.ai.domain.ModelCatalog
import app.notekea.core.download.domain.DownloadFile
import app.notekea.core.llm.domain.ModelSize

/** The catalog, keeping only the models of a size this version knows, smallest first. */
fun ModelCatalogDto.toDomain(): ModelCatalog = ModelCatalog(
    models.mapNotNull { it.toDomain() }.sortedBy { it.size },
    reranker.toDomain()
)

/** The model, or null when its size is not one this version knows. */
fun ChatModelDto.toDomain(): ChatModel? = ModelSize.fromId(size)?.let {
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

fun ModelFileDto.toDomain(): DownloadFile = DownloadFile(
    fileName,
    url,
    sizeBytes,
    sha256.lowercase()
)
