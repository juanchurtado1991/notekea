package app.notekea.core.presentation.platform

import androidx.compose.runtime.staticCompositionLocalOf
import app.notekea.core.notes.domain.RelativePath

val LocalWebSourceUpdater = staticCompositionLocalOf<((RelativePath) -> Unit)?> { null }
