package app.notekea.editor.presentation.markdown

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.text.input.InputTransformation
import androidx.compose.foundation.text.input.TextFieldBuffer
import app.notekea.core.domain.StringPatterns.NEW_LINE_CHAR
import app.notekea.core.domain.lineEndAt
import app.notekea.core.domain.lineStartAt

/** Tells [onTyped] the line each key writes in, by its start, or none when the key ends it. */
internal class TypedLine(
    private val onTyped: (IndexedValue<String>?) -> Unit
) : InputTransformation {
    @OptIn(ExperimentalFoundationApi::class)
    override fun TextFieldBuffer.transformInput() {
        if (changes.changeCount == 0) return
        val text = asCharSequence()

        val isBroken = (0 until changes.changeCount).any {
            val range = changes.getRange(changeIndex = it)
            NEW_LINE_CHAR in text.substring(startIndex = range.min, endIndex = range.max)
        }

        if (isBroken || !selection.collapsed) return onTyped(null)
        val start = text.lineStartAt(index = selection.end)
        val end = text.lineEndAt(index = selection.end)

        onTyped(
            IndexedValue(
                index = start,
                value = text.substring(startIndex = start, endIndex = end)
            )
        )
    }
}
