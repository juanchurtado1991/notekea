package app.notekea.core.ui.environment

import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import app.notekea.core.common.files.RelativePath

val LocalChartPicture = staticCompositionLocalOf<(@Composable (RelativePath, Modifier) -> Unit)?> { null }
