package app.notekea.feature.editor.presentation.markdown

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.text.input.InputTransformation
import androidx.compose.foundation.text.input.TextFieldBuffer
import app.notekea.core.common.StringPatterns.NEW_LINE_CHAR
import app.notekea.core.common.lineAt

internal class TypedLine(private val onTyped: (IndexedValue<String>?) -> Unit) : InputTransformation {
    @OptIn(ExperimentalFoundationApi::class)
    override fun TextFieldBuffer.transformInput() {
        if (changes.changeCount == 0) return
        val text = asCharSequence()

        val isBroken = (0 until changes.changeCount).any {
            val range = changes.getRange(it)
            NEW_LINE_CHAR in text.substring(range.min, range.max)
        }

        onTyped(if (isBroken || !selection.collapsed) null else text.lineAt(selection.end))
    }
}
