package app.notekea.chat.domain.writing

/**
 * A site a note from the web names as its source links the page of it that was read: the 12B wrote the sites bare, or
 * as notes (`[[garvillo.com]]`), whose brackets were then taken out as no such note exists (held-out web 5,
 * 2026-12-15). Of two pages of one site nothing says which, so it stays as written.
 */
internal object SiteLinks {
    /** [text] with each site of [pages] written as a note, or alone on its line, made the link to its page. */
    fun of(text: String, pages: List<ReadPage>): String {
        val sites = pages
            .distinctBy { it.address }
            .groupBy { it.host }
            .mapValues { (_, read) -> read.singleOrNull() }

        return SITE.replace(input = text) { found ->
            val (asNote, mark, alone) = found.destructured

            val site = asNote
                .ifEmpty { alone }
                .lowercase()
                .removePrefix(prefix = "www.")

            val page = sites[site]
            if (page == null) found.value else "$mark[${page.host}](${page.address})"
        }
    }

    // "[[site.org]]" anywhere, or "site.org" alone on its line, in a list or not.
    private val SITE = Regex(
        pattern = "(?m)\\[\\[([\\w.-]+\\.\\w{2,})]]|" +
            "^([ \\t]*(?:[-*+][ \\t]+|\\d+[.)][ \\t]+)?)([\\w.-]+\\.\\w{2,})(?=[ \\t]*$)"
    )
}
