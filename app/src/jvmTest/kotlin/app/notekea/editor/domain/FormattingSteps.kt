package app.notekea.editor.domain

import app.notekea.core.domain.lineEndAt
import app.notekea.core.domain.lineStartAt
import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.notes.domain.links.LinkResolver
import app.notekea.core.notes.domain.links.NoteLink
import app.notekea.core.notes.domain.links.relativeTo
import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals

/** The note as a person edits it: the toolbar's edits at a selection or the cursor, and typing over a selection. */
internal class FormattingSteps(var text: String) {
    private val formatter = MarkdownFormatter()
    private val listEditing = ListEditing()

    // Nothing selected and the cursor at the start: an empty range whose last is -1.
    private var selection = IntRange(
        0,
        -1
    )
    val cursor: Int get() = selection.last + 1

    fun select(part: String, action: FormatAction) {
        val start = text.indexOf(part)

        apply(
            start,
            start + part.length,
            action
        )
    }

    fun at(index: Int, action: FormatAction?) {
        if (action == null) {
            selection = index..<index
        } else {
            apply(index, index, action)
        }
    }

    /** The cursor at the end of [line], then [key] pressed there, if any. */
    fun atEndOf(line: String, key: ListAction?) {
        val end = text.indexOf(string = line) + line.length
        selection = end..<end
        key?.let { key(it) }
    }

    fun key(action: ListAction) {
        val edit = listEditing.edit(
            text,
            selection.first,
            selection.last + 1,
            action
        ) ?: return

        text = text.replaceRange(
            edit.start,
            edit.end,
            edit.replacement
        )

        selection = edit.selectionStart..<edit.selectionEnd
    }

    fun lineAtCursor(): String {
        val start = text.lineStartAt(selection.first)
        val end = text.lineEndAt(selection.first)
        return text.substring(start, end)
    }

    fun atLineOf(line: String, action: FormatAction) = at(
        text.indexOf(string = line) + 1,
        action
    )

    fun type(text: String) {
        this.text = this.text.replaceRange(selection, text)
        val end = selection.first + text.length
        selection = end..<end
    }

    fun selected(): String = text.substring(selection)

    fun lineWith(part: String): String = text.lines().first { it.contains(part) }

    fun rangeOfLines(first: String, last: String): IntRange {
        val start = text.lastIndexOf(
            char = '\n',
            startIndex = text.indexOf(first)
        ) + 1

        val end = text.indexOf(
            '\n',
            text.indexOf(last)
        )

        return start..<end
    }

    fun tag(name: String): FormatAction.Tag = FormatAction.Tag(name)

    private fun apply(start: Int, end: Int, action: FormatAction) {
        val edit = formatter.format(
            text,
            start,
            end,
            action
        )

        text = text.replaceRange(
            edit.start,
            edit.end,
            edit.replacement
        )

        selection = edit.selectionStart..<edit.selectionEnd
    }
}
