package app.notekea.editor.presentation.viewmodel

import androidx.compose.ui.text.TextRange
import app.notekea.core.domain.lineEndAt
import app.notekea.core.domain.lineStartAt
import app.notekea.editor.domain.CarriedEdit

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
        val isHeld = now.substring(start, end) == held
        text = now
        selection = if (isHeld) TextRange(start, end) else TextRange(end)
    }

    private fun linesOf(text: String, range: TextRange): String =
        text.substring(text.lineStartAt(range.min), text.lineEndAt(range.max))
}
