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
        val grown = now.length - text.length

        selection = when {
            now.startsWith(text.substring(0, selection.max)) -> selection

            now.endsWith(text.substring(selection.min)) -> TextRange(selection.min + grown, selection.max + grown)

            // It changed, or the text on both sides of it did: only one written once can be told from another.
            else -> onceIn(now)
                ?.takeIf { onceIn(text) != null }
                ?.let { TextRange(it, it + held.length) }
                ?: TextRange(CarriedEdit.offsetAfter(selection.max, text, now))
        }

        text = now
    }

    private fun onceIn(text: String): Int? = text.indexOf(held).takeIf { it >= 0 && it == text.lastIndexOf(held) }

    private fun linesOf(text: String, range: TextRange): String =
        text.substring(text.lineStartAt(range.min), text.lineEndAt(range.max))
}
