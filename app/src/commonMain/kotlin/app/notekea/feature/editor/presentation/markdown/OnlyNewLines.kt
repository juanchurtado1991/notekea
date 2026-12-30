package app.notekea.feature.editor.presentation.markdown

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.text.input.InputTransformation
import androidx.compose.foundation.text.input.TextFieldBuffer
import app.notekea.core.common.StringPatterns.NEW_LINE_CHAR

/** Drops the `\r` of text pasted by the field's own menu or Shift+Insert: a save would write `\r\r\n`. */
@OptIn(ExperimentalFoundationApi::class)
internal object OnlyNewLines : InputTransformation {
    private const val CARRIAGE_RETURN = '\r'

    override fun TextFieldBuffer.transformInput() {
        val changed = changedRange() ?: return

        for (index in minOf(changed.max, length - 1) - 1 downTo changed.min) {
            val isCrLf = charAt(index = index) == CARRIAGE_RETURN &&
                charAt(index = index + 1) == NEW_LINE_CHAR

            if (isCrLf) {
                replace(
                    index,
                    index + 1,
                    ""
                )
            }
        }
    }
}
