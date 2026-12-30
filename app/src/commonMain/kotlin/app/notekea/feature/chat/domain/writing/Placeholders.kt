package app.notekea.feature.chat.domain.writing

import app.notekea.core.common.markdown.LinkPipe
import app.notekea.core.common.markdown.MarkdownCode
import app.notekea.core.common.markdown.MarkdownPatterns
import app.notekea.core.common.markdown.TableRow
import app.notekea.core.notes.domain.files.TextFolder

internal object Placeholders {
    private val SLOT = Regex("^[(\\[]\\s*([^!^()\\[\\]\\s][^()\\[\\]]*)[)\\]][.:;,]?$")

    private val INSIDE = Regex("(?<![\\[\\]!\\w])\\[\\p{L}[^\\[\\]\\n]+](?![(\\[\\]:])")

    fun isIn(text: String, sources: List<String>): Boolean {
        val written = TextFolder.fold(sources.joinToString("\n"))

        return partsOf(text = text).any { part ->
            val slot = SLOT
                .matchEntire(part)
                ?.groupValues
                ?.get(1)
                ?.trim()

            val isWords = slot != null && slot.any { it.isLetter() }

            isWords && TextFolder.fold(text = slot.orEmpty()) !in written
        }
    }

    fun slotIn(text: String, sources: List<String>): String? {
        val written = TextFolder.fold(sources.joinToString("\n"))

        val prose = MarkdownCode
            .linesOutsideFences(text)
            .joinToString("\n") {
                it.replace(MarkdownPatterns.INLINE_CODE, "")
            }

        return INSIDE
            .findAll(input = prose)
            .map { it.value }
            .firstOrNull {
                TextFolder.fold(text = it) !in written
            }
    }

    private fun partsOf(text: String): List<String> = MarkdownCode
        .linesOutsideFences(text)
        .flatMap { line ->
            val cells = TableRow.rowOf(line)?.let { row ->
                TableRow.cellsOf(
                    row,
                    false,
                    LinkPipe.IN_CELL
                )
            }

            cells ?: listOf(LineEdit.textOf(line))
        }.map { it.trim() }
}
