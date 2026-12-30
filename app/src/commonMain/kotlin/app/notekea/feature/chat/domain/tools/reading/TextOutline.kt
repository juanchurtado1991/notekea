package app.notekea.feature.chat.domain.tools.reading

import app.notekea.core.common.markdown.LineMarks
import app.notekea.core.notes.domain.text.OutlineFinder

internal object TextOutline {
    private val finder = OutlineFinder()
    private val WORDS = Regex("[\\p{L}\\p{N}]+(['’-][\\p{L}\\p{N}]+)*+")

    fun of(text: String): List<OutlinePart> {
        val headings = finder.headings(text)

        val parts = headings.mapIndexed { index, heading ->
            val next = headings
                .drop(n = index + 1)
                .firstOrNull { it.level <= heading.level }

            OutlinePart(
                heading.text,
                heading.level,
                heading.offset,
                next?.offset ?: text.length
            )
        }

        val before = OutlinePart(
            "",
            0,
            0,
            headings.firstOrNull()?.offset ?: text.length
        )

        return listOf(before).filter { it.textIn(text).isNotBlank() } + parts
    }

    fun find(parts: List<OutlinePart>, section: String): OutlinePart? {
        val asked = LineMarks.of(section.trim())
        val wanted = (if (asked.isHeading) asked.headingTitle else section.trim()).lowercase()

        val named = parts.filter { it.level > 0 }

        return named.firstOrNull {
            it.heading.lowercase() == wanted
        }
            ?: named.firstOrNull {
                wanted in it.heading.lowercase()
            }
    }

    fun wordsIn(text: String): Int = WORDS.findAll(text).count()
}
