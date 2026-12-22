package app.notekea.editor.presentation.view

import androidx.compose.foundation.gestures.BringIntoViewSpec

/**
 * Scrolls only as far as needed; a request as tall as the editor is the text field taking the keyboard on a click, so
 * it scrolls nothing.
 */
object EditorBringIntoViewSpec : BringIntoViewSpec {
    override fun calculateScrollDistance(offset: Float, size: Float, containerSize: Float): Float {
        val end = offset + size

        return when {
            size >= containerSize -> 0f
            offset < 0f -> offset
            end > containerSize -> end - containerSize
            else -> 0f
        }
    }
}
