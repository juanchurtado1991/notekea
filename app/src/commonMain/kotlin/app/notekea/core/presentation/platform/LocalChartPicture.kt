package app.notekea.core.presentation.platform

import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import app.notekea.core.notes.domain.RelativePath

/**
 * Draws the chart at a path of the vault in the room it is given: how a note shows `![[Flow.canvas]]`. The window
 * gives it; where there is none, a chart shows as a file.
 */
val LocalChartPicture =
    staticCompositionLocalOf<(@Composable (RelativePath, Modifier) -> Unit)?> { null }
