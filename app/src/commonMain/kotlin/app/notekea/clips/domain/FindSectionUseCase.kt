package app.notekea.clips.domain

import app.notekea.core.domain.Outcome
import app.notekea.core.domain.StringPatterns
import app.notekea.core.domain.markdown.MarkdownPatterns
import app.notekea.core.web.domain.PageProblem
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope

/**
 * The pages under a page's own path, before clipping: from the site's llms.txt first, then its sitemap.xml, then the
 * page's own links. A page that says when it was published is an article of its own (a story, a post, an encyclopedia's
 * entry): the pages beside it are others, not its section.
 */
class FindSectionUseCase(
    private val fetcher: PageFetcher,
    private val ranker: SectionRanker
) {
    /**
     * The pages under the page at [url]. With a [depth] over 1 and no index of the site to list them, the pages
     * those link are followed too, [depth] levels in all and at most [most] pages, [onFound] told how many so far.
     * [isClipped] is a section the person has already: its pages are its own, whatever day this one says.
     */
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
            .within(
                url = place,
                candidates = linked
            ).copy(canGoDeeper = true)

        // An index of the site that lists nothing under this page gives way to the page's own links that are.
        val section = listed?.takeIf { it.isUnderPage || !ownLinks.isUnderPage } ?: ownLinks

        val isArticle = (!isClipped && PUBLISHED.any { it in page.html }) ||
            (section.isOtherSubjects && section.urls.size > MOST_SUBJECTS)

        val urls = section.urls.takeIf { section.isUnderPage || !isArticle }.orEmpty() - page.url

        val found = section.copy(
            urls = urls,
            isIndex = section.canGoDeeper && isIndex(page.html, urls.size)
        )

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

        // More than can be clipped: the pages closest to the one pasted first (500 of Kotlin's, its Android ones).
        val ranked = ranker.ranked(page, found) ?: found.urls

        return Outcome.Success(found.capped(ranked))
    }

    // The section one level at a time: each page of a level read for the pages it links under the section, a few at
    // once, until [levels] are done or there are more than a deep clip takes.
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

    // A page of few words for each page it links is a list of them (WordPress's documentation: 23 links, a line each).
    private fun isIndex(html: String, links: Int): Boolean {
        if (links < FEW_LINKS) return false

        val words = html
            .replace(NOT_TEXT, replacement = " ")
            .replace(TAG, replacement = " ")
            .split(StringPatterns.WHITESPACE)
            .count { it.isNotEmpty() }

        return words / links < WORDS_A_LINK
    }

    // The first index file [name] above the page that lists pages under its path; null when none does.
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

    // "- [Axiom](https://x.com/axiom.md): Send traces to Axiom" as "Axiom: Send traces to Axiom", by its address.
    private fun aboutIn(text: String): Map<String, String> = ENTRY
        .findAll(input = text)
        .associate { match ->
            val (title, url, description) = match.destructured

            url.trim() to listOf(title.trim(), description.trim())
                .filter {
                    it.isNotEmpty()
                }.joinToString(": ")
        }

    // How an index file writes its pages' addresses: [links] finds them, each address in [addressGroup].
    private class Index(
        val links: Regex,
        val addressGroup: Int
    )

    private companion object {
        // The pages read at once for their links: a site answers a few at a time without slowing.
        const val AT_ONCE = 4
        const val FEW_LINKS = 5
        const val WORDS_A_LINK = 60

        // The same exception as [SectionLinks.isOtherSubjects]: more pages than a small manual keeps flat.
        const val MOST_SUBJECTS = 60

        // How a page states the day it was published, to search engines and to who shares it.
        val PUBLISHED = listOf("\"datePublished\"", "article:published_time")

        val NOT_TEXT = Regex(
            "<(script|style|nav|header|footer|svg)\\b.*?</\\1>",
            setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL)
        )

        val TAG = Regex("<[^>]+>")

        // "- [Axiom](https://x.com/axiom.md): Send traces to Axiom": its text, address and what follows its colon.
        val ENTRY = Regex("${MarkdownPatterns.WEB_LINK.pattern}(?::[ \\t]*([^\\n]*))?")
        const val LLMS = "llms.txt"
        const val SITEMAP = "sitemap.xml"

        // An llms.txt lists its pages as Markdown links, a sitemap as <loc> addresses.
        val LLMS_INDEX = Index(
            MarkdownPatterns.WEB_LINK,
            MarkdownPatterns.WEB_ADDRESS_GROUP
        )

        val SITEMAP_INDEX = Index(
            Regex("<loc>\\s*(https?://[^<\\s]+)\\s*</loc>"),
            1
        )
    }
}
