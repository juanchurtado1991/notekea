package app.notekea.chat.domain.plan

import app.notekea.chat.domain.language.ReplyLanguage

/**
 * A note written from web pages lists, by the code, the pages it was written from that its text does not link: the
 * model named them as plain sites ("Rome2rio.com") or left one out (the live web suite, batch 12, 2026-12-12).
 */
internal object PageSources {
    /** [text] with a sources section of every page of [pages] it does not link, headed in [language]. */
    fun listed(text: String, pages: List<ReadPage>, language: ReplyLanguage): String {
        val unlinked = pages
            .distinctBy { it.address }
            .filterNot { text.contains(other = it.address) }

        if (unlinked.isEmpty()) return text

        val heading = if (language == ReplyLanguage.SPANISH) SPANISH_HEADING else ENGLISH_HEADING

        val lines = unlinked.joinToString(separator = "\n") { page ->
            "- [${nameOf(page = page)}](${page.address})"
        }

        return "${text.trimEnd()}\n\n$heading\n$lines"
    }

    // The page's title when it has one, else its site; brackets dropped, as they would end the link's text.
    private fun nameOf(page: ReadPage): String {
        val title = page
            .title
            .trim()
            .removePrefix(prefix = "# ")
            .replace(regex = BRACKETS, replacement = "")
            .take(n = MOST_TITLE)

        return title.ifBlank {
            page
                .address
                .substringAfter(delimiter = "://")
                .substringBefore(delimiter = '/')
        }
    }

    private const val ENGLISH_HEADING = "## Sources"
    private const val SPANISH_HEADING = "## Fuentes"
    private const val MOST_TITLE = 100
    private val BRACKETS = Regex(pattern = "[\\[\\]]")
}
