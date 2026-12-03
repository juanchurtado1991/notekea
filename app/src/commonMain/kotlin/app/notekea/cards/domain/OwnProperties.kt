package app.notekea.cards.domain

import app.notekea.core.notes.domain.frontmatter.YamlValues

/**
 * The lines of a note's properties that Obsidian keeps for itself (tags, aliases, cssclasses), each with the list
 * under it: how the note is kept, not what it says. The developer's rule of 2026-12-02: "What are the tags of the
 * meeting?" is not studied.
 */
internal object OwnProperties {
    /** The index of the line that closes the properties of [lines]; 0 in a note with no properties. */
    fun endOf(lines: List<String>): Int {
        val isOpened = lines.firstOrNull()?.let(::isFence) == true
        return if (isOpened) lines.drop(n = 1).indexOfFirst(::isFence) + 1 else 0
    }

    /** The indexes of [lines] that write one of those properties; none in a note with no properties. */
    fun of(lines: List<String>): Set<Int> {
        val end = endOf(lines = lines)
        var isOwn = false

        // A line with no name of its own goes on with the property above it: an item of its list.
        return (1 until end).filterTo(destination = HashSet()) { index ->
            val name = NAME
                .find(input = lines[index])
                ?.groupValues
                ?.get(index = 1)

            if (name != null) isOwn = name.lowercase() in YamlValues.LIST_KEYS
            isOwn
        }
    }

    private fun isFence(line: String): Boolean = line.trim() == FENCE

    private const val FENCE = "---"
    private val NAME = Regex(pattern = "^([\\w-]+)\\s*:")
}
