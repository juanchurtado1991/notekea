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

            return QUOTED
                .findAll(input = text.take(firstLinkAt(text)))
                .map {
                    Named(
                        it.groupValues[1],
                        note
                    )
                }.toList()
        }

    /** "[said]" means [note], a title or a path. */
    data class Named(
        val said: String,
        val note: String
    )

    private companion object {
        val QUOTED = Regex("[\"“«]([^\"”»]+)[\"”»]")

        // Where the first wiki link of [text] starts: the phrases before it are what it means.
        fun firstLinkAt(text: String): Int = MarkdownPatterns.WIKI_LINK
            .find(text)
            ?.range
            ?.first ?: text.length
    }
}
