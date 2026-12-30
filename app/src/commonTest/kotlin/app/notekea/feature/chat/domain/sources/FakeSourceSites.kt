package app.notekea.feature.chat.domain.sources

import app.notekea.core.common.files.RelativePath
import app.notekea.feature.chat.domain.writing.PageProgress
import kotlinx.coroutines.CompletableDeferred

class FakeSourceSites(
    private val pages: List<SourcePage> = emptyList(),
    private val sites: List<String> = listOf("x.org")
) : SourceSites {
    var held: CompletableDeferred<Unit>? = null

    var isOffline = false

    val clipped = mutableListOf<String>()

    val asked = mutableListOf<String>()

    override suspend fun sitesOf(vaultPath: String) = sites

    override suspend fun pagesFor(
        vaultPath: String,
        question: String,
        onProgress: suspend (PageProgress) -> Unit
    ): List<SourcePage> {
        asked += question
        return pages
    }

    override suspend fun clip(
        vaultPath: String,
        pages: List<SourcePage>,
        onProgress: suspend (PageProgress) -> Unit
    ): List<ClippedPage> {
        held?.await()
        if (isOffline) return emptyList()
        clipped += pages.map { it.url }

        return pages.map {
            ClippedPage(RelativePath("Web sources/Docs/Store.md"), "A store needs the shop plugin.")
        }
    }
}
