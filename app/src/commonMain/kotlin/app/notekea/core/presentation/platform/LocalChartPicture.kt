package app.notekea.core.presentation.platform

import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import app.notekea.core.notes.domain.RelativePath

val LocalChartPicture = staticCompositionLocalOf<(@Composable (RelativePath, Modifier) -> Unit)?> { null }
