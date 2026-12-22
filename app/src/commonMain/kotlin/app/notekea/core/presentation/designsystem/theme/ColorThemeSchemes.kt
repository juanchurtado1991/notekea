package app.notekea.core.presentation.designsystem.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color
import app.notekea.core.appearance.domain.ColorTheme
import app.notekea.core.presentation.designsystem.theme.palette.HarborPalette
import app.notekea.core.presentation.designsystem.theme.palette.ThemeColorSets
import app.notekea.core.presentation.designsystem.theme.palette.ThemeColors

/**
 * The light and dark color schemes of every [ColorTheme]: [ColorTheme.HARBOR] uses [HarborSchemes] as it
 * is, and the others are built from their [ThemeColors].
 */
object ColorThemeSchemes {
    private val schemes: Map<Pair<ColorTheme, Boolean>, ColorScheme> by lazy {
        ColorTheme
            .entries
            .flatMap { theme ->
                listOf(true, false).map { dark ->
                    (theme to dark) to build(theme, dark)
                }
            }.toMap()
    }

    fun of(
        theme: ColorTheme,
        darkTheme: Boolean
    ): ColorScheme = schemes.getValue(theme to darkTheme)

    private fun build(theme: ColorTheme, darkTheme: Boolean): ColorScheme = when {
        theme == ColorTheme.HARBOR -> {
            HarborSchemes.forTheme(darkTheme)
        }

        darkTheme -> {
            schemeOf(
                darkColorScheme(),
                ThemeColorSets.dark.getValue(theme),
                HarborPalette.ErrorDark,
                HarborPalette.OnColorDark
            )
        }

        else -> {
            schemeOf(
                lightColorScheme(),
                ThemeColorSets.light.getValue(theme),
                HarborPalette.ErrorLight,
                HarborPalette.OnColorLight
            )
        }
    }

    private fun schemeOf(
        base: ColorScheme,
        colors: ThemeColors,
        error: Color,
        onError: Color
    ): ColorScheme = with(colors) {
        base.copy(
            lead,
            onLead,
            selection,
            onSelection,
            secondary = lead,
            onSecondary = onLead,
            secondaryContainer = raised,
            onSecondaryContainer = ink,
            surfaceContainerLowest = page,
            surfaceContainerLow = surface,
            surfaceContainer = sidebar,
            surfaceContainerHigh = raised,
            surfaceContainerHighest = raised,
            scrim = Color.Black,
            tertiary = accent,
            onTertiary = onLead,
            background = page,
            onBackground = ink,
            surface = surface,
            surfaceDim = sidebar,
            surfaceBright = chrome,
            onSurface = ink,
            surfaceVariant = raised,
            onSurfaceVariant = muted,
            outline = outline,
            outlineVariant = divider,
            error = error,
            onError = onError
        )
    }
}
