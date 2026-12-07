package app.notekea.clips.data

import org.jsoup.nodes.Document

/**
 * What a page drawn by JavaScript says of itself (a playground, an app): its descriptions for search engines and
 * links, each once, where Readability finds no article (the developer's github.io playground, 2026-12-07). A page that
 * shows text of its own (a login, a missing page) is not one: none for it.
 */
internal object PageDescription {
    private const val METAS =
        "meta[name=description], meta[property=og:description], meta[name=twitter:description]"
    private const val LINKED = "script[type=application/ld+json]"

    // Fewer words than this in the page's body, and no form (a login's), is a page its script draws.
    private const val SHELL_WORDS = 10
    private const val UNICODE = 5
    private const val HEX = 16

    private val LD_DESCRIPTION =
        Regex(pattern = "\"description\"\\s*:\\s*\"((?:[^\"\\\\]|\\\\.)*)\"")
    private val ESCAPE = Regex(pattern = "\\\\(u[0-9a-fA-F]{4}|.)")
    private val SPACE = Regex(pattern = "\\s+")

    /** The descriptions of [document], longest first, none another says; none when its body shows text. */
    fun of(document: Document): List<String> {
        val shown = document
            .body()
            .text()
            .split(SPACE)
            .count { it.isNotBlank() }

        val isShell = shown < SHELL_WORDS && document.select("form").isEmpty()
        if (!isShell) return emptyList()

        val metas = document.select(METAS).map { it.attr("content") }

        // The page's own, the first: an item list's or a publisher's come after it.
        val linked = document
            .select(LINKED)
            .firstNotNullOfOrNull {
                LD_DESCRIPTION
                    .find(input = it.data())
                    ?.groupValues
                    ?.get(1)
            }
            ?.let { decoded(text = it) }

        val all = (metas + listOfNotNull(linked))
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .sortedByDescending { it.length }

        // One kept once, and one a longer one already says ("Try it" inside "Try it in the browser") left out.
        return all.filterIndexed { index, text ->
            all.take(n = index).none { it.contains(other = text, ignoreCase = true) }
        }
    }

    // A JSON string's escapes: \n, \/, \", \\ and é.
    private fun decoded(text: String): String = ESCAPE.replace(input = text) { match ->
        val escaped = match.groupValues[1]

        when {
            escaped.length == UNICODE -> {
                escaped
                    .drop(n = 1)
                    .toInt(radix = HEX)
                    .toChar()
                    .toString()
            }

            escaped == "n" -> {
                "\n"
            }

            escaped == "t" -> {
                " "
            }

            else -> {
                escaped
            }
        }
    }
}
