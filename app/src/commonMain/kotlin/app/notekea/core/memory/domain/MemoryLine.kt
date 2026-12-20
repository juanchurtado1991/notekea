package app.notekea.core.memory.domain

import app.notekea.core.domain.markdown.MarkdownPatterns

/**
 * One fact of the chat's memory (`docs/agent-memory.md`): a line of `Notekea/Memory.md` under its [section], its
 * [text] as the model is given it, and the hidden comment that says when and how it was learnt ([origin]).
 */
data class MemoryLine(
    val section: MemorySection,
    val text: String,
    val origin: String?
) {
    /**
     * Every name a line of *People and names* settles: each phrase in quotes before the link means its note, so
     * `"the weekly review" and "la revisión semanal" are [[Work/Weekly review]]` settles both (the loop's fifth run
     * asked which for the second); none for a line of another section or of another shape.
     */
    val names: List<Named>
        get() {
            if (section != MemorySection.PEOPLE) return emptyList()

            val note =
                MarkdownPatterns.notesLinkedIn(text = text).firstOrNull() ?: return emptyList()

            return QUOTED
                .findAll(input = text.take(n = firstLinkAt(text = text)))
                .map {
                    Named(
                        said = it.groupValues[1],
                        note = note
                    )
                }
                .toList()
        }

    /** "[said]" means the note [note], as a wikilink names it: a title or a path. */
    data class Named(
        val said: String,
        val note: String
    )

    private companion object {
        val QUOTED = Regex(pattern = "[\"“«]([^\"”»]+)[\"”»]")

        // Where the first wiki link of [text] starts: the phrases before it are what it means.
        fun firstLinkAt(text: String): Int =
            MarkdownPatterns.WIKI_LINK.find(input = text)?.range?.first ?: text.length
    }
}
