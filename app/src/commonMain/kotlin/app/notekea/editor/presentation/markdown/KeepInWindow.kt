package app.notekea.editor.presentation.markdown

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.text.input.InputTransformation
import androidx.compose.foundation.text.input.TextFieldBuffer
import androidx.compose.foundation.text.input.delete
import androidx.compose.ui.text.TextRange

/**
 * Keeps the text field's edits inside the note's [window]: the field reads the hidden text as part of the window's
 * edges, so a selection stops at the edges and a deletion takes only its part of the window.
 */
internal class KeepInWindow(private val window: () -> TextRange) : InputTransformation {
    @OptIn(ExperimentalFoundationApi::class)
    override fun TextFieldBuffer.transformInput() {
        val shown = window()

        val changed = originalChangedRange()

        if (changed == null) {
            selection = TextRange(
                shown.clamp(selection.start),
                shown.clamp(selection.end)
            )

            return
        }

        if (changed in shown) return
        // Only a deletion reaches the text outside: what is typed or pasted replaces the selection, which is inside.
        revertAllChanges()
        val from = shown.clamp(changed.min)

        delete(
            from,
            shown.clamp(changed.max)
        )

        selection = TextRange(from)
    }

    private fun TextRange.clamp(offset: Int): Int = offset.coerceIn(
        min,
        max
    )
}
