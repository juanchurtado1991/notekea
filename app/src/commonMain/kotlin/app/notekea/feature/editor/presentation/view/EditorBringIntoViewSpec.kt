package app.notekea.feature.editor.presentation.view

import androidx.compose.foundation.gestures.BringIntoViewSpec

/** A request as tall as the editor is the field taking the keyboard on a click, so it scrolls nothing. */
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
