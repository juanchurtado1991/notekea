package app.notekea.core.presentation.designsystem.components.markdown

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import com.mikepenz.markdown.compose.extendedspans.ExtendedSpans

/**
 * Places to mark in rendered Markdown, such as Find's matches. [rangesIn] is read at paint time, so its state repaints
 * the marks without a new layout.
 */
class TextMarks(
    val color: Color,
    val rangesIn: (String) -> List<IntRange>
) {
    internal fun spans(): @Composable () -> ExtendedSpans = {
        remember(this) { ExtendedSpans(MarksPainter(this)) }
    }
}
