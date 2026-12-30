package app.notekea.feature.chat.domain.sources

import app.notekea.core.common.Outcome
import app.notekea.core.web.domain.PageProblem
import app.notekea.feature.chat.domain.writing.PageProgress

interface SourceSites {
    suspend fun sitesOf(vaultPath: String): List<String>

    suspend fun pagesFor(
        vaultPath: String,
        question: String,
        onProgress: suspend (PageProgress) -> Unit
    ): Outcome<List<SourcePage>, PageProblem>

    suspend fun clip(
        vaultPath: String,
        pages: List<SourcePage>,
        onProgress: suspend (PageProgress) -> Unit
    ): List<ClippedPage>
}
