package app.notekea.core.presentation.platform

import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import app.notekea.core.notes.domain.RelativePath

/**
 * Draws the canvas at a vault path in the room it is given, for `![[Flow.canvas]]`; without one, a canvas shows as a
 * file.
 */
val LocalChartPicture = staticCompositionLocalOf<(@Composable (RelativePath, Modifier) -> Unit)?> { null }
