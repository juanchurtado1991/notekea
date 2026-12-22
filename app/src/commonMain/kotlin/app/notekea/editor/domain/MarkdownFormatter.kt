package app.notekea.editor.domain

import app.notekea.core.domain.StringPatterns
import app.notekea.core.domain.StringPatterns.NEW_LINE
import app.notekea.core.domain.StringPatterns.NEW_LINE_CHAR
import app.notekea.core.domain.lineEndAt
import app.notekea.core.domain.lineStartAt
import app.notekea.core.domain.markdown.InlineMarks
import app.notekea.core.domain.markdown.MarkdownSyntax
import app.notekea.core.notes.domain.TextEdit
import app.notekea.core.notes.domain.isTableRow
import app.notekea.core.notes.domain.links.NoteLink
import app.notekea.core.notes.domain.links.isWikiLinkable
import app.notekea.core.notes.domain.links.markdownLink

/**
 * What a formatting toolbar button does to a note's text, as a single [TextEdit]. With a selection, bold and italic
 * toggle it, line styles toggle on every selected line and blocks hold it; without one, it inserts an example with the
 * placeholder selected.
 */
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
        if (action is FormatAction.Embed && isTableRow(text, start)) {
            // In a table the file goes into the cell, its `|` escaped so the row keeps its columns.
            val markdown = action.markdown.replace(
                MarkdownSyntax.LINK_LABEL_SEPARATOR,
                MarkdownSyntax.LINK_LABEL_SEPARATOR_ESCAPED
            )

            return TextEdit(start, end, markdown, start + markdown.length, start + markdown.length)
        }

        // A table or a divider holds no text: it goes after the selection, which stays in the note.
        val holdsNothing = action is FormatAction.Table || action == FormatAction.Divider

        // After an embedded file or a divider, typing goes on under it.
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

    /**
     * Bold or italic: wraps the selection or the word at the cursor, unwrapping when the marks are around or inside it;
     * outside a word it inserts [placeholder] to type over.
     */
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
            val inner = selected.substring(
                mark.length,
                selected.length - mark.length
            )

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

    /** The word [offset] is inside (letters or digits on both sides), or null between words. */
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

    /** Whether the same stars on both sides hold an italic: one, or three with bold; two are bold alone. */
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

    /** [style] on every line the selection touches, or off when every non-empty one already has it. */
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
                    style.add(
                        line,
                        ++number
                    )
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

        val cursor = (start + styled.first().length - lines.first().length).coerceAtLeast(
            lineStart
        )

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

        // `[[C# notes]]` would point to a heading of "C": such a name is reached by a Markdown link instead.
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

    /** The tag in place of the selection, with a space before it when needed and one after it to keep typing. */
    private fun tag(text: String, start: Int, end: Int, action: FormatAction.Tag): TextEdit {
        val isAfterText = start > 0 && !text[start - 1].isWhitespace()
        val space = if (isAfterText) StringPatterns.SPACE else StringPatterns.EMPTY
        val tag = space + MarkdownSyntax.TAG_MARK + action.name + StringPatterns.SPACE
        return TextEdit(start, end, tag, start + tag.length, start + tag.length)
    }

    /** [selected] between [before] and [after] in place of [start] until [end], with [selected] selected. */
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
