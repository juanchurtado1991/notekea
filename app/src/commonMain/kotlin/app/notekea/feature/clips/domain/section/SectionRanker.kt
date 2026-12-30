package app.notekea.feature.clips.domain.section

import app.notekea.core.embedding.domain.TextEmbedder
import app.notekea.feature.clips.domain.article.FetchedPage

class SectionRanker(private val textEmbedder: TextEmbedder) {
    suspend fun ranked(page: FetchedPage, links: SectionLinks): List<String>? {
        val query = "${titleOf(page)} ${SectionLinks.wordsOf(page.url)}".trim()
        val texts = links.urls.map { links.aboutOf(it) }

        val scores = scoresOf(textEmbedder, query, texts) ?: return null

        return links
            .urls
            .zip(scores)
            .sortedByDescending { it.second }
            .map { it.first }
    }

    private fun titleOf(page: FetchedPage): String = TITLE
        .find(page.html)
        ?.groupValues
        ?.get(1)
        ?.trim()
        .orEmpty()

    private companion object {
        val TITLE = Regex("<title[^>]*>([^<]*)</title>", RegexOption.IGNORE_CASE)
    }
}
