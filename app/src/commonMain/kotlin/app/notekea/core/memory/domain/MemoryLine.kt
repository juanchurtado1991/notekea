package app.notekea.core.memory.domain

import app.notekea.core.domain.markdown.MarkdownPatterns

/**
 * One fact of the chat's memory: [text] as the model gets it, and [origin], the hidden comment saying when and how it
 * was learnt.
 */
data class MemoryLine(
    val section: MemorySection,
    val text: String,
    val origin: String?
) {
    /**
     * Every name a *People and names* line settles: each quoted phrase before the link means its note, so
     * `"a" and "b" are [[Note]]` settles both.
     */
    val names: List<Named>
        get() {
            if (section != MemorySection.PEOPLE) return emptyList()

            val note = MarkdownPatterns.notesLinkedIn(text).firstOrNull() ?: return emptyList()

            return quoted.map { Named(it, note) }
        }

    /** Each phrase [text] quotes before its first link: what the line is about, in the person's words. */
    val quoted: List<String>
        get() = QUOTED
            .findAll(input = text.take(firstLinkAt(text)))
            .map { it.groupValues[1] }
            .toList()

    /** Whether [text] is only a name, in the file's own shape: `"a" is [[Note]]`, or are the folder `Path/`. */
    val isName: Boolean
        get() = NAME.matches(text)

    /** [text] without the [names] said as one of [said] (lowercase); null when it settles no other. */
    fun without(said: Set<String>): String? {
        if (names.none { it.said.lowercase() in said }) return text

        val quoted = QUOTED.findAll(text.take(firstLinkAt(text))).toList()
        val kept = quoted.filter { it.groupValues[1].lowercase() !in said }
        if (kept.isEmpty()) return null

        return text.replaceRange(
            quoted.first().range.first..quoted.last().range.last,
            kept.joinToString { it.value }
        )
    }

    /** "[said]" means [note], a title or a path. */
    data class Named(
        val said: String,
        val note: String
    )

    private companion object {
        const val PHRASE = "[\"“«]([^\"”»]+)[\"”»]"
        val QUOTED = Regex(PHRASE)
        val FOLDER = MarkdownPatterns.codeOpeningWith("\\S")

        val NAME = Regex(
            "$PHRASE(?:(?:,| and) $PHRASE)* (?:is|are) (?:${MarkdownPatterns.WIKI_LINK.pattern}|the folder $FOLDER)\\.?"
        )

        // Where the first wiki link of [text] starts: the phrases before it are what it means.
        fun firstLinkAt(text: String): Int = MarkdownPatterns.WIKI_LINK
            .find(text)
            ?.range
            ?.first ?: text.length
    }
}
