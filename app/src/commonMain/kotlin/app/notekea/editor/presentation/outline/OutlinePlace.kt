package app.notekea.editor.presentation.outline

import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Where a note's outline goes (design 3, 2026-12-18): in the page's right margin, [MARGIN_WIDTH] wide, while the pane
 * is at least [MARGIN_MIN_PANE_DP] wide, else a button on the toolbar that opens it; nowhere without headings.
 */
internal enum class OutlinePlace {
    MARGIN, BUTTON, NONE;

    companion object {
        private const val MARGIN_MIN_PANE_DP = 900

        /** The room the margin's outline takes at the pane's right edge. */
        val MARGIN_WIDTH = 200.dp

        fun of(paneWidth: Dp, hasHeadings: Boolean): OutlinePlace = when {
            !hasHeadings -> NONE
            paneWidth >= MARGIN_MIN_PANE_DP.dp -> MARGIN
            else -> BUTTON
        }
    }
}
