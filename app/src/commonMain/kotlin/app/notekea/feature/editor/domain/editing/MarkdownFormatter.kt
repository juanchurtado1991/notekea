package app.notekea.feature.editor.domain.editing

import app.notekea.core.common.StringPatterns
import app.notekea.core.common.StringPatterns.NEW_LINE
import app.notekea.core.common.StringPatterns.NEW_LINE_CHAR
import app.notekea.core.common.lineEndAt
import app.notekea.core.common.lineStartAt
import app.notekea.core.common.markdown.InlineMarks
import app.notekea.core.common.markdown.MarkdownSyntax
import app.notekea.core.notes.domain.links.NoteLink
import app.notekea.core.notes.domain.links.isWikiLinkable
import app.notekea.core.notes.domain.links.markdownLink
import app.notekea.core.notes.domain.text.TextEdit
import app.notekea.core.notes.domain.text.isInTable
import app.notekea.feature.editor.domain.blocks.LineStyle
import app.notekea.feature.editor.domain.blocks.MarkdownBlocks
import app.notekea.feature.editor.domain.embeds.Embed

class MarkdownFormatter {
    private val blocks = MarkdownBlocks()

    fun format(
        text: String,
        selectionStart: Int,
        selectionEnd: Int,
        action: FormatAction
    ): TextEdit {
        val start = minOf(selectionStart, selectionEnd).coerceIn(0..text.length)
        val end = maxOf(selectionStart, selectionEnd).coerceIn(0..text.length)

        return when (action) {
            is FormatAction.Line -> styleLines(text, start, end, action.style, action.placeholder)
            is FormatAction.Block -> block(text, start, end, action)
            is FormatAction.Inline -> inline(text, start, end, action)
        }
    }

    private fun block(
        text: String,
        start: Int,
        end: Int,
        action: FormatAction.Block
    ): TextEdit {
        if (action is FormatAction.Embed && isInTable(text, start)) {
            val markdown = MarkdownSyntax.inCell(action.markdown)
            return TextEdit(start, end, markdown, start + markdown.length, start + markdown.length)
        }

        val holdsNothing = action is FormatAction.Table || action == FormatAction.Divider

        return blocks.edit(
            text,
            if (holdsNothing) end else start,
            end,
            action is FormatAction.Embed || action == FormatAction.Divider,
            blocks.of(action)
        )
    }

    private fun inline(
        text: String,
        start: Int,
        end: Int,
        action: FormatAction.Inline
    ): TextEdit = when (action) {
        is FormatAction.Wrap -> {
            wrap(
                text,
                start,
                end,
                action.mark,
                action.placeholder
            )
        }

        is FormatAction.NoteLink -> {
            noteLink(text, start, end, action)
        }

        is FormatAction.WebLink -> {
            val cursor = start + action.markdown.length
            TextEdit(start, end, action.markdown, cursor, cursor)
        }

        is FormatAction.Tag -> {
            tag(text, start, end, action)
        }
    }

    private fun wrap(
        text: String,
        start: Int,
        end: Int,
        mark: String,
        placeholder: String
    ): TextEdit {
        val word = if (start == end) {
            wordAround(text, start)
        } else {
            start until end
        }

        if (word == null) {
            return insert(
                start,
                end,
                before = mark,
                selected = placeholder,
                after = mark
            )
        }

        val from = word.first
        val to = word.last + 1

        val selected = text.substring(from, to)

        if (InlineMarks.isWrapped(selected, mark)) {
            val inner = selected.substring(mark.length, selected.length - mark.length)

            return insert(from, to, inner)
        }

        if (isMarkedAround(text, from, to, mark)) {
            return insert(
                from - mark.length,
                to + mark.length,
                selected
            )
        }

        return insert(from, to, before = mark, selected = selected, after = mark)
    }

    private fun wordAround(text: String, offset: Int): IntRange? {
        val isWord = { char: Char ->
            char.isLetterOrDigit() || char == StringPatterns.UNDERSCORE_CHAR
        }

        val isOutsideWord =
            offset == 0 ||
                offset == text.length ||
                !isWord(text[offset - 1]) ||
                !isWord(text[offset])

        if (isOutsideWord) return null

        var from = offset
        while (from > 0 && isWord(text[from - 1])) from--
        var to = offset
        while (to < text.length && isWord(text[to])) to++

        return from until to
    }

    private fun isMarkedAround(
        text: String,
        start: Int,
        end: Int,
        mark: String
    ): Boolean = if (mark == MarkdownSyntax.ITALIC) {
        isItalicAround(text, start, end)
    } else {
        text.regionMatches(
            start - mark.length,
            mark,
            0,
            mark.length
        ) &&
            text.regionMatches(
                end,
                mark,
                0,
                mark.length
            )
    }

    private fun isItalicAround(text: String, start: Int, end: Int): Boolean {
        val before = (start - 1 downTo 0)
            .takeWhile {
                text[it] == MarkdownSyntax.ITALIC_CHAR
            }.size

        val after = (end until text.length)
            .takeWhile {
                text[it] == MarkdownSyntax.ITALIC_CHAR
            }.size

        return before == after &&
            before > 0 &&
            before != MarkdownSyntax.BOLD.length
    }

    private fun styleLines(
        text: String,
        start: Int,
        end: Int,
        style: LineStyle,
        placeholder: String
    ): TextEdit {
        val lineStart = text.lineStartAt(start)

        val hasLastNewLine = end > start && text.getOrNull(index = end - 1) == NEW_LINE_CHAR
        val lastLineEnd = if (hasLastNewLine) end - 1 else end

        val lineEnd = text.lineEndAt(lastLineEnd)

        val lines = text.substring(startIndex = lineStart, endIndex = lineEnd).split(NEW_LINE_CHAR)

        if (start == end && lines.single().isBlank()) {
            return insert(
                lineStart,
                lineEnd,
                before = style.add(StringPatterns.EMPTY, 1),
                selected = placeholder
            )
        }

        val filled = lines.filter { it.isNotBlank() }

        val isOn = filled.isNotEmpty() && filled.all { style.matches(it) }
        var number = 0

        val styled = lines.map { line ->
            when {
                line.isBlank() -> {
                    line
                }

                isOn -> {
                    style.remove(line)
                }

                else -> {
                    style.add(line, ++number)
                }
            }
        }

        val replacement = styled.joinToString(NEW_LINE)

        if (start != end) {
            return TextEdit(
                lineStart,
                lineEnd,
                replacement,
                lineStart,
                lineStart + replacement.length
            )
        }

        val cursor = (start + styled.first().length - lines.first().length).coerceAtLeast(lineStart)

        return TextEdit(
            lineStart,
            lineEnd,
            replacement,
            cursor,
            cursor
        )
    }

    private fun noteLink(
        text: String,
        start: Int,
        end: Int,
        action: FormatAction.NoteLink
    ): TextEdit {
        val target = action.target

        val selected = text.substring(start, end)

        // `[[C# notes]]` would point to a heading of "C", so such a name uses a Markdown link.
        val markdownSource = action.source?.takeUnless { isWikiLinkable(target) }

        if (markdownSource != null) {
            val link = markdownLink(
                selected.ifBlank { action.path.nameWithoutExtension },
                action.path,
                markdownSource
            )

            return TextEdit(start, end, link, start + link.length, start + link.length)
        }

        val label = selected.takeIf {
            it.isNotBlank() && it != target
        }

        val labelPart = label
            ?.let {
                MarkdownSyntax.LINK_LABEL_SEPARATOR + it
            }.orEmpty()

        val link = MarkdownSyntax.WIKI_LINK_OPEN + target + labelPart + MarkdownSyntax.WIKI_LINK_CLOSE

        return TextEdit(start, end, link, start + link.length, start + link.length)
    }

    private fun tag(text: String, start: Int, end: Int, action: FormatAction.Tag): TextEdit {
        val isAfterText = start > 0 && !text[start - 1].isWhitespace()
        val space = if (isAfterText) StringPatterns.SPACE else StringPatterns.EMPTY
        val tag = space + MarkdownSyntax.TAG_MARK + action.name + StringPatterns.SPACE
        return TextEdit(start, end, tag, start + tag.length, start + tag.length)
    }

    private fun insert(
        start: Int,
        end: Int,
        selected: String,
        before: String = StringPatterns.EMPTY,
        after: String = StringPatterns.EMPTY
    ): TextEdit = TextEdit(
        start,
        end,
        before + selected + after,
        start + before.length,
        start + before.length + selected.length
    )
}
