package app.notekea.editor.presentation.toolbar

import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Which formatting groups fit beside Source and Find; what is left out opens from More, so the toolbar stays one line.
 */
enum class ToolbarFit(
    val showsLinks: Boolean,
    val showsLists: Boolean
) {
    ALL(true, true),
    WITHOUT_LISTS(true, false),
    TEXT_ONLY(false, false);

    companion object {
        private const val ALL_MIN_WIDTH_DP = 446
        private const val LINKS_MIN_WIDTH_DP = 346

        fun of(width: Dp): ToolbarFit = when {
            width >= ALL_MIN_WIDTH_DP.dp -> ALL
            width >= LINKS_MIN_WIDTH_DP.dp -> WITHOUT_LISTS
            else -> TEXT_ONLY
        }
    }
}
