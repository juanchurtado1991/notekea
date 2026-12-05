package app.notekea.core.presentation.designsystem.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color
import app.notekea.core.presentation.designsystem.theme.palette.HarborPalette

/** The light and dark schemes of the Harbor theme, with the same roles as the app's theme roles. */
object HarborSchemes {
    val dark: ColorScheme = darkColorScheme(
        primary = HarborPalette.PrimaryDark,
        onPrimary = HarborPalette.OnColorDark,
        primaryContainer = HarborPalette.PrimaryContainerDark,
        onPrimaryContainer = HarborPalette.InkDark,
        secondary = HarborPalette.PrimaryDark,
        onSecondary = HarborPalette.OnColorDark,
        secondaryContainer = HarborPalette.SurfaceVariantDark,
        onSecondaryContainer = HarborPalette.InkDark,
        // The containers the components ask for by name: without them Material's own purple-grey showed.
        surfaceContainerLowest = HarborPalette.BackgroundDark,
        surfaceContainerLow = HarborPalette.SurfaceDark,
        surfaceContainer = HarborPalette.SidebarDark,
        surfaceContainerHigh = HarborPalette.SurfaceVariantDark,
        surfaceContainerHighest = HarborPalette.SurfaceVariantDark,
        scrim = Color.Black,
        tertiary = HarborPalette.AccentDark,
        onTertiary = HarborPalette.OnColorDark,
        background = HarborPalette.BackgroundDark,
        onBackground = HarborPalette.InkDark,
        surface = HarborPalette.SurfaceDark,
        surfaceDim = HarborPalette.SidebarDark,
        surfaceBright = HarborPalette.ChromeDark,
        onSurface = HarborPalette.InkDark,
        surfaceVariant = HarborPalette.SurfaceVariantDark,
        onSurfaceVariant = HarborPalette.MutedDark,
        outline = HarborPalette.OutlineDark,
        outlineVariant = HarborPalette.OutlineVariantDark,
        error = HarborPalette.ErrorDark,
        onError = HarborPalette.OnColorDark
    )

    val light: ColorScheme = lightColorScheme(
        primary = HarborPalette.PrimaryLight,
        onPrimary = HarborPalette.OnColorLight,
        primaryContainer = HarborPalette.PrimaryContainerLight,
        onPrimaryContainer = HarborPalette.OnPrimaryContainerLight,
        secondary = HarborPalette.PrimaryLight,
        onSecondary = HarborPalette.OnColorLight,
        secondaryContainer = HarborPalette.SurfaceVariantLight,
        onSecondaryContainer = HarborPalette.InkLight,
        // The containers the components ask for by name: without them Material's own purple-grey showed.
        surfaceContainerLowest = HarborPalette.BackgroundLight,
        surfaceContainerLow = HarborPalette.SurfaceLight,
        surfaceContainer = HarborPalette.SidebarLight,
        surfaceContainerHigh = HarborPalette.SurfaceVariantLight,
        surfaceContainerHighest = HarborPalette.SurfaceVariantLight,
        scrim = Color.Black,
        tertiary = HarborPalette.AccentLight,
        onTertiary = HarborPalette.OnColorDark,
        background = HarborPalette.BackgroundLight,
        onBackground = HarborPalette.InkLight,
        surface = HarborPalette.SurfaceLight,
        surfaceDim = HarborPalette.SidebarLight,
        surfaceBright = HarborPalette.ChromeLight,
        onSurface = HarborPalette.InkLight,
        surfaceVariant = HarborPalette.SurfaceVariantLight,
        onSurfaceVariant = HarborPalette.MutedLight,
        outline = HarborPalette.OutlineLight,
        outlineVariant = HarborPalette.OutlineVariantLight,
        error = HarborPalette.ErrorLight,
        onError = HarborPalette.OnColorLight
    )

    fun forTheme(darkTheme: Boolean): ColorScheme = if (darkTheme) dark else light
}
