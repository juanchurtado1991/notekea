package app.notekea.clips.domain

import app.notekea.core.embedding.domain.TextEmbedder

/**
 * Ranks a section's pages by meaning, most like the pasted page first, with the notes' embedding model, from what the
 * site says of each ([SectionLinks.about]) or its address words.
 */
class SectionRanker(private val textEmbedder: TextEmbedder) {
    /** [links]' addresses, the closest to [page] first; null when the model cannot say. */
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
