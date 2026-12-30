package app.notekea.core.ui.environment

import androidx.compose.runtime.staticCompositionLocalOf
import app.notekea.core.common.files.RelativePath

val LocalWebSourceUpdater = staticCompositionLocalOf<((RelativePath) -> Unit)?> { null }
