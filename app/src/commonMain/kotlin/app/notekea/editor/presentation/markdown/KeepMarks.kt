package app.notekea.editor.presentation.markdown

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.text.input.InputTransformation
import androidx.compose.foundation.text.input.TextFieldBuffer
import androidx.compose.foundation.text.input.delete
import androidx.compose.ui.text.TextRange

/**
 * Keeps the hidden marks whole, as [MarkEditing] says: the field takes them for part of the text beside them, so a key
 * there would select them, or delete one and leave its pair alone.
 */
internal class KeepMarks(private val shown: () -> ShownText) : InputTransformation {
    @OptIn(ExperimentalFoundationApi::class)
    override fun TextFieldBuffer.transformInput() {
        val shown = shown()
        val hasMarks = shown.elements.isNotEmpty() || shown.lineMarks.isNotEmpty()

        if (!hasMarks) return
        val editing = MarkEditing(shown)

        val before = originalChangedRange()
        val after = changedRange()

        if (before == null || after == null) {
            selection = editing.settled(selection)
            return
        }

        val start = before.min
        val end = before.max
        val text = asCharSequence().substring(after.min, after.max)

        val edit = if (start == end) {
            editing.insertion(start, text)
        } else {
            editing
                .replacement(
                    start = start,
                    end = end,
                    text = text,
                    isSelection = !originalSelection.collapsed
                ).takeIf {
                    it.deleted != listOf(start until end) || it.insertAt != start
                }
        } ?: return

        revertAllChanges()
        apply(edit)
    }

    private fun TextFieldBuffer.apply(edit: MarkEdit) {
        val (before, after) = edit.deleted.partition { it.last < edit.insertAt }

        after.asReversed().forEach {
            delete(
                it.first,
                it.last + 1
            )
        }

        replace(edit.insertAt, edit.insertAt, edit.inserted)

        before.asReversed().forEach {
            delete(
                it.first,
                it.last + 1
            )
        }

        val removed = edit.deleted.sumOf { range ->
            range.count { it < edit.cursorAfter }
        }

        selection = TextRange(edit.cursorAfter - removed + edit.inserted.length)
    }
}
