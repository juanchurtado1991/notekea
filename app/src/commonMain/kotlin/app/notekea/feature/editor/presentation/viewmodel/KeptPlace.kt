package app.notekea.feature.editor.presentation.viewmodel

import androidx.compose.ui.text.TextRange
import app.notekea.core.common.lineEndAt
import app.notekea.core.common.lineStartAt
import app.notekea.feature.editor.domain.editing.CarriedEdit
import app.notekea.feature.editor.domain.editing.LineMatches

internal class KeptPlace(private val asked: String, selection: TextRange, val visit: Int) {
    private val held = asked.substring(selection.min, selection.max)
    private val lines = linesOf(asked, selection)
    private var text = asked

    var selection: TextRange = selection
        private set

    val isTextAsAsked: Boolean get() = text == asked

    val areLinesAsAsked: Boolean get() = linesOf(text, selection) == lines

    fun follow(now: String) {
        if (now == text) return
        val span = LineMatches(text, now).around(selection.min, selection.max)
        val before = text.substring(span.before)
        val after = now.substring(span.after)
        val min = selection.min - span.before.first
        val start = CarriedEdit.offsetAfter(min, before, after)
        val end = CarriedEdit.offsetAfter(selection.max - span.before.first, before, after)
        // Text written right before what is held moves it, though it leaves its first offset where it was.
        val moved = min + after.length - before.length

        val heldAt = listOf(start, moved)
            .firstOrNull { it >= 0 && after.startsWith(held, it) }
            ?.plus(span.after.first)
            ?: onceIn(now).takeIf { onceIn(text) != null }

        text = now
        selection = heldAt?.let { TextRange(it, it + held.length) } ?: TextRange(span.after.first + end)
    }

    private fun onceIn(text: String): Int? = text.indexOf(held).takeIf { it >= 0 && it == text.lastIndexOf(held) }

    private fun linesOf(text: String, range: TextRange): String =
        text.substring(text.lineStartAt(range.min), text.lineEndAt(range.max))
}
