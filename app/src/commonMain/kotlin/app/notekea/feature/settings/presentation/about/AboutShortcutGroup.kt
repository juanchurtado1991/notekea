package app.notekea.feature.settings.presentation.about

import androidx.compose.runtime.Immutable
import org.jetbrains.compose.resources.StringResource

@Immutable
data class AboutShortcutGroup(val title: StringResource, val shortcuts: List<AboutShortcut>)
