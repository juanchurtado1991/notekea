package app.notekea.feature.editor.presentation.markdown

import androidx.compose.ui.text.TextRange
import app.notekea.core.notes.domain.text.TextEdit

/** The note for the edits that do not go through the field, so they keep whole the marks the person cannot see. */
internal class MarkedText(private val text: String, isSource: Boolean) {
    private val shown = ShownTextBuilder().of(
        text,
        TextRange(0, text.length),
        if (isSource) ShownMarks.WRITTEN else ShownMarks.HIDDEN
    )

    fun replaced(selection: TextRange, by: String): TextEdit {
        val editing = MarkEditing(shown)

        val edit = if (selection.collapsed) {
            editing.insertion(selection.min, by) ?: MarkEdit(selection.min, inserted = by)
        } else {
            editing.replacement(
                selection.min,
                selection.max,
                by,
                true
            )
        }

        return edit.on(text)
    }

    /** Wide enough to hold whole every format and link that the selection cuts. */
    fun whole(selection: TextRange): TextRange {
        val cut = shown.elements.firstOrNull { isCut(it, selection) } ?: return selection
        return whole(TextRange(minOf(selection.min, cut.start), maxOf(selection.max, cut.end)))
    }

    fun read(selection: TextRange): String {
        val cut = shown.elements.filter { isCut(it, selection) }

        return (selection.min until selection.max)
            .filterNot { offset -> cut.any { offset in it.opening || offset in it.closing } }
            .joinToString("") { text[it].toString() }
    }

    private fun isCut(element: MarkdownElement, selection: TextRange): Boolean {
        val isTouched = selection.min < element.end && selection.max > element.start
        val isInside = selection.min >= element.contentStart && selection.max <= element.contentEnd
        val isAround = selection.min <= element.start && selection.max >= element.end
        return !selection.collapsed && isTouched && !isInside && !isAround
    }
}
