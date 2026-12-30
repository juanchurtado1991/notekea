package app.notekea.feature.editor.presentation.toolbar

import app.notekea.core.common.lineEndAt
import app.notekea.core.common.lineStartAt
import app.notekea.feature.editor.domain.blocks.LineStyle
import app.notekea.feature.editor.presentation.markdown.HighlightKind
import app.notekea.feature.editor.presentation.markdown.MarkdownHighlighter

class ActiveFormats {
    private val highlighter = MarkdownHighlighter()

    fun at(text: CharSequence, cursor: Int): Set<ToolbarFormat> {
        val position = cursor.coerceIn(0, text.length)

        val lineStart = text.lineStartAt(position)

        val lineEnd = text.lineEndAt(position)

        val line = text.substring(lineStart, lineEnd)

        val column = position - lineStart

        val inline = highlighter
            .highlight(text = line)
            .filter {
                column in it.start..it.end
            }.mapNotNull {
                FORMATS[it.kind]
            }

        val list = when {
            LineStyle.Checklist.matches(line) -> ToolbarFormat.CHECKLIST
            LineStyle.Bullet.matches(line) -> ToolbarFormat.BULLET_LIST
            else -> null
        }

        return (inline + listOfNotNull(list)).toSet()
    }

    private companion object {
        val FORMATS = mapOf(
            HighlightKind.BOLD to ToolbarFormat.BOLD,
            HighlightKind.ITALIC to ToolbarFormat.ITALIC,
            HighlightKind.HEADING_1 to ToolbarFormat.HEADING,
            HighlightKind.HEADING_2 to ToolbarFormat.HEADING,
            HighlightKind.HEADING_3 to ToolbarFormat.HEADING,
            HighlightKind.HEADING_4 to ToolbarFormat.HEADING,
            HighlightKind.HEADING_5 to ToolbarFormat.HEADING,
            HighlightKind.HEADING_6 to ToolbarFormat.HEADING,
            HighlightKind.WIKI_LINK to ToolbarFormat.NOTE_LINK,
            HighlightKind.TAG to ToolbarFormat.TAG
        )
    }
}
