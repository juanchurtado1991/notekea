package app.notekea.ai.domain

import app.notekea.core.download.domain.DownloadFile
import app.notekea.core.llm.domain.ModelSize

/** A catalog shaped like the bundled one, with small files so tests can count their bytes. */
object ModelCatalogs {
    val reranker = DownloadFile(
        "reranker.gguf",
        "https://models.test/reranker.gguf",
        40,
        "r"
    )
    val small = model(
        ModelSize.COMPACT,
        8,
        8,
        2,
        100
    )
    val medium = model(
        ModelSize.STANDARD,
        16,
        8,
        4,
        200
    )
    val large = model(
        ModelSize.LARGE,
        32,
        16,
        8,
        300
    )
    val catalog = ModelCatalog(
        listOf(small, medium, large),
        reranker
    )

    private fun model(
        size: ModelSize,
        memoryGb: Int,
        withGpuGb: Int,
        videoGb: Int,
        bytes: Long
    ) = ChatModel(
        size,
        "Model ${size.id}",
        DownloadFile(
            "${size.id}.gguf",
            "https://models.test/${size.id}.gguf",
            bytes,
            size.id
        ),
        memoryGb,
        withGpuGb,
        videoGb
    )
}
