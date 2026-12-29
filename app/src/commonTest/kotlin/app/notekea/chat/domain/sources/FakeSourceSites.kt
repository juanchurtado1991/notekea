package app.notekea.chat.domain.sources

import app.notekea.chat.domain.writing.PageProgress
import app.notekea.core.notes.domain.RelativePath
import kotlinx.coroutines.CompletableDeferred

/** The vault's [sites], x.org unless said, with [pages], which all clip to a page about the shop plugin. */
class FakeSourceSites(
    private val pages: List<SourcePage> = emptyList(),
    private val sites: List<String> = listOf("x.org")
) : SourceSites {
    /** A clip waits for it, when set. */
    var held: CompletableDeferred<Unit>? = null

    /** No page can be reached: a clip writes nothing. */
    var isOffline = false

    val clipped = mutableListOf<String>()

    /** The questions its pages were looked for with. */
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
            ClippedPage(
                RelativePath("Web sources/Docs/Store.md"),
                "A store needs the shop plugin."
            )
        }
    }
}
