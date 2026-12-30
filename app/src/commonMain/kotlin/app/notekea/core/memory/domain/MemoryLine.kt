package app.notekea.core.memory.domain

import app.notekea.core.common.markdown.MarkdownPatterns

data class MemoryLine(
    val section: MemorySection,
    val text: String,
    val origin: String?
) {
    val names: List<Named>
        get() {
            if (section != MemorySection.PEOPLE) return emptyList()

            val note = MarkdownPatterns.notesLinkedIn(text).firstOrNull() ?: return emptyList()

            return quoted.map { Named(it, note) }
        }

    val quoted: List<String>
        get() = QUOTED
            .findAll(input = text.take(firstLinkAt(text)))
            .map { it.groupValues[1] }
            .toList()

    val isName: Boolean
        get() = NAME.matches(text)

    fun without(said: Set<String>): String? {
        if (names.none { it.said.lowercase() in said }) return text

        val quoted = QUOTED.findAll(text.take(firstLinkAt(text))).toList()
        val kept = quoted.filter { it.groupValues[1].lowercase() !in said }
        if (kept.isEmpty()) return null

        return text.replaceRange(quoted.first().range.first..quoted.last().range.last, kept.joinToString { it.value })
    }

    data class Named(val said: String, val note: String)

    private companion object {
        const val PHRASE = "[\"“«]([^\"”»]+)[\"”»]"
        val QUOTED = Regex(PHRASE)
        val FOLDER = MarkdownPatterns.codeOpeningWith("\\S")

        val NAME = Regex(
            "$PHRASE(?:(?:,| and) $PHRASE)* (?:is|are) (?:${MarkdownPatterns.WIKI_LINK.pattern}|the folder $FOLDER)\\.?"
        )

        fun firstLinkAt(text: String): Int = MarkdownPatterns.WIKI_LINK
            .find(text)
            ?.range
            ?.first ?: text.length
    }
}
