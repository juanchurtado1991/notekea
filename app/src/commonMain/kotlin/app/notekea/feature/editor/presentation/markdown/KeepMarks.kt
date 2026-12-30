package app.notekea.feature.editor.presentation.markdown

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.text.input.InputTransformation
import androidx.compose.foundation.text.input.TextFieldBuffer
import androidx.compose.ui.text.TextRange

/** The field treats hidden marks as part of the adjacent text, so a key there could break a pair. */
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
                    it != MarkEdit(start, listOf(start until end), text)
                }
        } ?: return

        revertAllChanges()
        val change = edit.on(asCharSequence())
        replace(change.start, change.end, change.replacement)
        selection = TextRange(change.selectionEnd)
    }
}
