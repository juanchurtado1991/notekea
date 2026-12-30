package app.notekea.feature.clips.domain.section

import app.notekea.core.common.Outcome
import app.notekea.core.common.StringPatterns
import app.notekea.core.common.markdown.MarkdownPatterns
import app.notekea.core.web.domain.PageProblem
import app.notekea.feature.clips.domain.article.MarkdownArticle
import app.notekea.feature.clips.domain.article.PageFetcher
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope

class FindSectionUseCase(private val fetcher: PageFetcher, private val ranker: SectionRanker) {
    suspend operator fun invoke(
        url: String,
        depth: Int = 1,
        most: Int = SectionLinks.MAX_DEEP_PAGES,
        isClipped: Boolean = false,
        onFound: suspend (pages: Int) -> Unit = {}
    ): Outcome<SectionLinks, PageProblem> {
        val page = when (val fetched = fetcher.fetch(url.trim())) {
            is Outcome.Success -> fetched.value
            is Outcome.Failure -> return fetched
        }

        val linked = SectionLinks.linksIn(page)
        val place = SectionLinks.placeOf(url.trim(), page.url)

        val listed = indexed(place, LLMS, LLMS_INDEX, linked)
            ?: indexed(place, SITEMAP, SITEMAP_INDEX, linked)

        val ownLinks = SectionLinks
            .within(url = place, candidates = linked)
            .copy(canGoDeeper = true)

        val section = listed?.takeIf { it.isUnderPage || !ownLinks.isUnderPage } ?: ownLinks

        val isArticle = (!isClipped && PUBLISHED.any { it in page.html }) ||
            (section.isOtherSubjects && section.urls.size > MOST_SUBJECTS)

        val urls = section.urls.takeIf { section.isUnderPage || !isArticle }.orEmpty() - page.url

        val found = section.copy(urls = urls, isIndex = section.canGoDeeper && isIndex(page.html, urls.size))

        val levels = depth.coerceIn(1, SectionLinks.FULL_DEPTH)

        val isDeepened =
            found.canGoDeeper &&
                levels > 1 &&
                found.urls.isNotEmpty()

        if (isDeepened) {
            return Outcome.Success(
                deepened(
                    page.url,
                    found,
                    levels,
                    most,
                    onFound
                )
            )
        }

        if (found.urls.size <= SectionLinks.MAX_PAGES) return Outcome.Success(found)

        val ranked = ranker.ranked(page, found) ?: found.urls

        return Outcome.Success(found.capped(ranked))
    }

    private suspend fun deepened(
        start: String,
        found: SectionLinks,
        levels: Int,
        most: Int,
        onFound: suspend (Int) -> Unit
    ): SectionLinks {
        val all = found.urls.toMutableList()
        var level = found.urls

        repeat(levels - 1) {
            val next = mutableListOf<String>()

            for (batch in level.chunked(AT_ONCE)) {
                if (all.size >= most) break

                val pages = coroutineScope {
                    batch
                        .map {
                            async { fetcher.fetch(it).valueOrNull() }
                        }.awaitAll()
                }

                pages.filterNotNull().forEach { read ->
                    val added = SectionLinks.newUnder(
                        found.prefix,
                        read,
                        all + start
                    )

                    all += added
                    next += added
                }

                onFound(all.size)
            }

            level = next
        }

        return found.copy(
            urls = all.take(most),
            more = (all.size - most).coerceAtLeast(0),
            rest = all.drop(most)
        )
    }

    private fun isIndex(html: String, links: Int): Boolean {
        if (links < FEW_LINKS) return false

        val words = html
            .replace(NOT_TEXT, replacement = " ")
            .replace(TAG, replacement = " ")
            .split(StringPatterns.WHITESPACE)
            .count { it.isNotEmpty() }

        return words / links < WORDS_A_LINK
    }

    private suspend fun indexed(
        url: String,
        name: String,
        index: Index,
        linked: List<String>
    ): SectionLinks? {
        SectionLinks.placesAbove(url = url, name = name).forEach { place ->
            val text = fetcher.fetch(place).valueOrNull()?.html ?: return@forEach

            // A site answers a missing file with its web page: that is no index.
            val isPage = !MarkdownArticle.isMarkdown(text) && "<urlset" !in text
            if (isPage) return@forEach

            val about = if (index == LLMS_INDEX) aboutIn(text) else emptyMap()

            val found = SectionLinks.within(
                url,
                index
                    .links
                    .findAll(input = text)
                    .map { it.groupValues[index.addressGroup].trim() }
                    .toList(),
                linked
            )

            if (found.urls.isNotEmpty()) {
                return found.copy(
                    about = about.filterKeys {
                        it in found.urls
                    }
                )
            }
        }

        return null
    }

    private fun aboutIn(text: String): Map<String, String> = ENTRY
        .findAll(input = text)
        .associate { match ->
            val (title, url, description) = match.destructured

            url.trim() to listOf(title.trim(), description.trim())
                .filter {
                    it.isNotEmpty()
                }.joinToString(": ")
        }

    private class Index(val links: Regex, val addressGroup: Int)

    private companion object {
        const val AT_ONCE = 4
        const val FEW_LINKS = 5
        const val WORDS_A_LINK = 60

        const val MOST_SUBJECTS = 60

        val PUBLISHED = listOf("\"datePublished\"", "article:published_time")

        val NOT_TEXT = Regex(
            "<(script|style|nav|header|footer|svg)\\b.*?</\\1>",
            setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL)
        )

        val TAG = Regex("<[^>]+>")

        val ENTRY = Regex("${MarkdownPatterns.WEB_LINK.pattern}(?::[ \\t]*([^\\n]*))?")
        const val LLMS = "llms.txt"
        const val SITEMAP = "sitemap.xml"

        val LLMS_INDEX = Index(MarkdownPatterns.WEB_LINK, MarkdownPatterns.WEB_ADDRESS_GROUP)

        val SITEMAP_INDEX = Index(Regex("<loc>\\s*(https?://[^<\\s]+)\\s*</loc>"), 1)
    }
}
