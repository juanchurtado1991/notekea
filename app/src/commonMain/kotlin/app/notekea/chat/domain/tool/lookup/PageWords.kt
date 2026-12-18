package app.notekea.chat.domain.tool.lookup

/**
 * What the model reads of a page: its words, each link by its own words, never its address, which is never
 * followed (`docs/agent-web.md`). A recipe page's first 3 000 characters were 58 % share-link addresses (fresh web 3).
 */
internal object PageWords {
    /** [text] with each link written as its words. */
    fun of(text: String): String = LINK.replace(input = text) { link ->
        link.groupValues[WORDS]
    }

    /** How far into [text] its first [count] characters of words reach, never ending inside a link. */
    fun reach(text: String, count: Int): Int {
        var said = 0
        var at = 0

        for (link in LINK.findAll(input = text)) {
            val before = link.range.first - at
            if (said + before >= count) return at + count - said
            said += before + link.groupValues[WORDS].length
            at = link.range.last + 1
            if (said >= count) return at
        }

        return minOf(text.length, at + count - said)
    }

    // A Markdown link as a page is written into ([text](address)): its words hold no brackets, its address no space.
    private val LINK = Regex(pattern = "\\[([^\\[\\]\\n]*)]\\([^()\\s]*\\)")
    private const val WORDS = 1
}
