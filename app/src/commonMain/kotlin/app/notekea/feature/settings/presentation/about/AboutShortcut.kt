package app.notekea.feature.settings.presentation.about

import androidx.compose.runtime.Immutable
import app.notekea.core.platform.domain.Shortcut
import org.jetbrains.compose.resources.StringResource

@Immutable
data class AboutShortcut(val label: StringResource, val shortcut: Shortcut)
