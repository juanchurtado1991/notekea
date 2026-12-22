package app.notekea.editor.presentation.markdown

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.text.input.InputTransformation
import androidx.compose.foundation.text.input.TextFieldBuffer
import androidx.compose.foundation.text.input.delete
import androidx.compose.ui.text.TextRange
import kotlin.math.max
import kotlin.math.min

/**
 * Keeps the text field's edits inside the note's [window]: the field reads the hidden text as part of the window's
 * edges, so a selection stops at the edges and a deletion takes only its part of the window.
 */
internal class KeepInWindow(private val window: () -> TextRange) : InputTransformation {
    @OptIn(ExperimentalFoundationApi::class)
    override fun TextFieldBuffer.transformInput() {
        val shown = window()

        if (changes.changeCount == 0) {
            selection = TextRange(
                shown.clamp(selection.start),
                shown.clamp(selection.end)
            )

            return
        }

        var start = Int.MAX_VALUE
        var end = 0

        for (change in 0 until changes.changeCount) {
            val range = changes.getOriginalRange(change)
            start = min(start, range.min)
            end = max(end, range.max)
        }

        if (start >= shown.min && end <= shown.max) return
        // Only a deletion reaches the text outside: what is typed or pasted replaces the selection, which is inside.
        revertAllChanges()
        val from = shown.clamp(start)

        delete(
            from,
            shown.clamp(end)
        )

        selection = TextRange(from)
    }

    private fun TextRange.clamp(offset: Int): Int = offset.coerceIn(
        min,
        max
    )
}
