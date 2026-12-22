package app.notekea.core.presentation.designsystem.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.ui.graphics.luminance

private const val DARK_LUMINANCE = 0.5f

/** Whether the theme shown is a dark one, whatever mode chose it. */
internal val ColorScheme.isDark: Boolean get() = background.luminance() < DARK_LUMINANCE
