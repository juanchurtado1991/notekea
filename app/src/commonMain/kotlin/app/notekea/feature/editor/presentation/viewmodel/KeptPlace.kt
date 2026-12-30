package app.notekea.feature.editor.presentation.viewmodel

import androidx.compose.ui.text.TextRange
import app.notekea.core.common.lineEndAt
import app.notekea.core.common.lineStartAt
import app.notekea.feature.editor.domain.editing.CarriedEdit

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
        val start = CarriedEdit.offsetAfter(selection.min, text, now)
        val end = CarriedEdit.offsetAfter(selection.max, text, now)
        // Text written right before what is held moves it, though it leaves its first offset where it was.
        val moved = selection.min + now.length - text.length
        val heldAt = listOf(start, moved).firstOrNull { it >= 0 && now.startsWith(held, it) }
        text = now
        selection = heldAt?.let { TextRange(it, it + held.length) } ?: TextRange(end)
    }

    private fun linesOf(text: String, range: TextRange): String =
        text.substring(text.lineStartAt(range.min), text.lineEndAt(range.max))
}
