package app.notekea.feature.editor.presentation.markdown

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.text.input.TextFieldBuffer
import androidx.compose.ui.text.TextRange

@OptIn(ExperimentalFoundationApi::class)
internal fun TextFieldBuffer.changedRange(): TextRange? = joined(List(changes.changeCount, changes::getRange))

@OptIn(ExperimentalFoundationApi::class)
internal fun TextFieldBuffer.originalChangedRange(): TextRange? =
    joined(List(changes.changeCount, changes::getOriginalRange))

private fun joined(ranges: List<TextRange>): TextRange? = if (ranges.isEmpty()) {
    null
} else {
    TextRange(ranges.minOf { it.min }, ranges.maxOf { it.max })
}
