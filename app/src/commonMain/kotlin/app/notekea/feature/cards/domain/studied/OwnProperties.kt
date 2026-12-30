package app.notekea.feature.cards.domain.studied

import app.notekea.core.notes.domain.frontmatter.FrontmatterBlocks
import app.notekea.core.notes.domain.frontmatter.YamlValues

internal object OwnProperties {
    fun endOf(lines: List<String>): Int = FrontmatterBlocks.closingLineOf(lines) ?: 0

    fun of(lines: List<String>): Set<Int> {
        val end = endOf(lines)
        var isOwn = false

        return (1 until end).filterTo(HashSet()) { index ->
            val name = NAME
                .find(lines[index])
                ?.groupValues
                ?.get(index = 1)

            if (name != null) isOwn = name.lowercase() in YamlValues.LIST_KEYS
            isOwn
        }
    }

    private val NAME = Regex("^([\\w-]+)\\s*:")
}
