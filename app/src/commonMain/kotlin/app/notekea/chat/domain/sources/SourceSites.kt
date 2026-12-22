package app.notekea.chat.domain.sources

import app.notekea.chat.domain.writing.PageProgress

/**
 * The sites the vault has web sources of, for questions its notes do not answer; it never looks outside sites already
 * clipped from.
 */
interface SourceSites {
    suspend fun sitesOf(vaultPath: String): List<String>

    suspend fun pagesFor(
        vaultPath: String,
        question: String,
        onProgress: suspend (PageProgress) -> Unit
    ): List<SourcePage>

    suspend fun clip(
        vaultPath: String,
        pages: List<SourcePage>,
        onProgress: suspend (PageProgress) -> Unit
    ): List<ClippedPage>
}
