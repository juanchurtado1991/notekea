package app.notekea.feature.editor.domain.embeds

import app.notekea.core.common.StringPatterns
import app.notekea.core.common.markdown.MarkdownPatterns
import app.notekea.core.common.markdown.MarkdownSyntax
import app.notekea.core.notes.domain.text.NoteDocument
import app.notekea.core.notes.domain.text.OutlineFinder
import app.notekea.core.notes.domain.text.OutlineHeading

class EmbeddedNoteText {
    private val outlineFinder = OutlineFinder()

    fun of(text: String, target: String): String? {
        val body = NoteDocument.fromText(text).body

        val anchor = MarkdownPatterns.anchorOfTarget(target)

        if (anchor.isEmpty()) return body.trim()

        MarkdownPatterns.blockOfAnchor(anchor)?.let { return block(body, it.trim()) }

        return section(body, MarkdownPatterns.headingsOfAnchor(anchor))
    }

    /** An `^id` alone on its line names the block above it, across at most one blank line. */
    private fun block(body: String, id: String): String? {
        val marker = blockMarker(id)

        val lines = body.split(StringPatterns.NEW_LINE_CHAR).map { it.trimEnd() }

        val marked = lines.indexOfFirst { marker.containsMatchIn(it) }

        if (id.isEmpty() || marked < 0) return null
        val isOwnLine = lines[marked].trim() == MarkdownSyntax.BLOCK_ANCHOR_CHAR + id

        val end = when {
            !isOwnLine -> marked
            lines.getOrNull(index = marked - 1)?.isBlank() == true -> marked - 2
            else -> marked - 1
        }

        val start = when {
            isOwnLine -> (end downTo 0).firstOrNull { lines[it].isBlank() }?.plus(1) ?: 0
            MarkdownSyntax.LIST_ITEM.containsMatchIn(lines[marked]) -> marked
            else -> (marked downTo 0).firstOrNull { lines[it].isBlank() }?.plus(1) ?: 0
        }

        if (end < start) return null

        return lines
            .subList(fromIndex = start, toIndex = end + 1)
            .joinToString(separator = StringPatterns.NEW_LINE)
            .replace(marker, StringPatterns.EMPTY)
            .trim()
    }

    private fun blockMarker(id: String): Regex = Regex("(^|\\s)\\^" + Regex.escape(id) + "\\s*$")

    private fun section(body: String, path: List<String>): String? {
        val headings = outlineFinder.headings(body)

        val parts = path.map { normalized(it) }.filter { it.isNotEmpty() }

        val index = indexOf(headings, parts) ?: return null

        val start = headings[index]

        val end = headings
            .drop(n = index + 1)
            .firstOrNull { it.level <= start.level }
            ?.offset ?: body.length

        return body.substring(start.offset, end).trim()
    }

    private fun indexOf(headings: List<OutlineHeading>, path: List<String>): Int? {
        if (path.isEmpty()) return null
        var part = 0
        var level = 0

        headings.forEachIndexed { index, heading ->
            if (heading.level <= level) {
                part = 0
                level = 0
            }

            if (normalized(heading = heading.text) == path[part]) {
                part++
                level = heading.level
                if (part == path.size) return index
            }
        }

        return null
    }

    private fun normalized(heading: String): String = NOT_IN_ANCHOR
        .replace(heading, StringPatterns.SPACE)
        .trim()
        .lowercase()

    companion object {
        private val NOT_IN_ANCHOR = Regex("[!\"#\$%&()*+,.:;<=>?@^`{|}~/\\[\\]\\\\\\s]+")
    }
}
