package app.notekea.editor.presentation.markdown

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.text.input.TextFieldBuffer
import androidx.compose.ui.text.TextRange

/** From the first to the last character this edit changed, as the text is now; null when it changed none. */
@OptIn(ExperimentalFoundationApi::class)
internal fun TextFieldBuffer.changedRange(): TextRange? = joined(List(changes.changeCount, changes::getRange))

/** From the first to the last character this edit changed, as the text was before it; null when it changed none. */
@OptIn(ExperimentalFoundationApi::class)
internal fun TextFieldBuffer.originalChangedRange(): TextRange? =
    joined(List(changes.changeCount, changes::getOriginalRange))

private fun joined(ranges: List<TextRange>): TextRange? = if (ranges.isEmpty()) {
    null
} else {
    TextRange(ranges.minOf { it.min }, ranges.maxOf { it.max })
}
