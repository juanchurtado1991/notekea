package app.notekea.clips.data

import org.jsoup.nodes.Document

/**
 * What a page that is no article says of itself: an app, a home page, a playground written in JavaScript. Its
 * descriptions for search engines and links (`description`, Open Graph, JSON-LD), each once, are worth keeping
 * where Readability finds nothing (the developer's clip of a github.io playground, 2026-12-07).
 */
internal object PageDescription {
    private const val METAS =
        "meta[name=description], meta[property=og:description], meta[name=twitter:description]"
    private val LD_DESCRIPTION =
        Regex(pattern = "\"description\"\\s*:\\s*\"((?:[^\"\\\\]|\\\\.)*)\"")

    /** The page's own descriptions, longest first, none said twice. */
    fun of(document: Document): List<String> {
        val metas = document.select(METAS).map { it.attr("content") }

        val linked = document.select("script[type=application/ld+json]").flatMap { script ->
            LD_DESCRIPTION
                .findAll(input = script.data())
                .map { it.groupValues[1].replace(oldValue = "\\\"", newValue = "\"") }
        }

        val all = (metas + linked)
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .sortedByDescending { it.length }

        // One kept once, and one a longer one already says ("Try it" inside "Try it in the browser") left out.
        return all.filterIndexed { index, text ->
            all.take(n = index).none { it.contains(other = text, ignoreCase = true) }
        }
    }
}
