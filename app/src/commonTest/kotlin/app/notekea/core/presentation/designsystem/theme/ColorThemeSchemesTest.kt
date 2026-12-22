package app.notekea.core.presentation.designsystem.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import app.notekea.core.appearance.domain.ColorTheme
import kotlin.test.Test
import kotlin.test.assertEquals

class ColorThemeSchemesTest {
    @Test
    fun `every text of every theme and mode reads on its background at WCAG AA`() {
        val failures = ColorTheme.entries.flatMap { theme ->
            listOf(false, true).flatMap { dark ->
                val mode = if (dark) "dark" else "light"

                pairsOf(
                    scheme = ColorThemeSchemes.of(theme, dark)
                ).filter { (_, text, background) ->
                    contrastOf(text, background) < WCAG_AA
                }.map { (name, text, background) ->
                    "$theme $mode $name %.2f".format(contrastOf(text, background))
                }
            }
        }

        assertEquals(emptyList(), failures)
    }

    @Test
    fun `Sky is the default, and every theme paints its sidebar and tabs apart from the page`() {
        val flat = ColorTheme.entries.flatMap { theme ->
            listOf(false, true).mapNotNull { dark ->
                val scheme = ColorThemeSchemes.of(theme, dark)

                theme.takeIf {
                    scheme.sidebarSurface == scheme.background ||
                        scheme.chromeSurface == scheme.background
                }
            }
        }

        assertEquals(
            ColorTheme.SKY to emptyList(),
            ColorTheme.DEFAULT to flat
        )
    }

    @Test
    fun `Harbor keeps its own palette, with dark text on its orange accent and its own text on selection`() {
        val light = ColorThemeSchemes.of(ColorTheme.HARBOR, false)
        val dark = ColorThemeSchemes.of(ColorTheme.HARBOR, true)

        assertEquals(
            listOf(Color(0xFF1868DB), Color(0xFFFFFFFF), Color(0xFF1558BC), Color(0xFFE06C00), Color(0xFF1F1F21)),
            listOf(light.primary, light.onPrimary, light.onPrimaryContainer, light.tertiary, light.onTertiary)
        )

        assertEquals(
            listOf(Color(0xFF669DF1), Color(0xFF1F1F21), Color(0xFFCECFD2), Color(0xFFF68909), Color(0xFF1F1F21)),
            listOf(dark.primary, dark.onPrimary, dark.onPrimaryContainer, dark.tertiary, dark.onTertiary)
        )
    }

    /** The lightest a card's label sits on: a white picture under the bottom of its shade. */
    private fun shadeOverWhite(scrim: Color): Color = scrim
        .copy(
            alpha = CARD_SHADE_ALPHA
        ).compositeOver(Color.White)

    /** The texts the app draws and what they are drawn on: the page, panes, selection, buttons, tags and links. */
    private fun pairsOf(scheme: ColorScheme) = with(scheme) {
        listOf(
            Triple("ink on page", onBackground, background),
            Triple("ink on surface", onSurface, surface),
            Triple("ink on variant", onSurface, surfaceVariant),
            Triple("muted on page", onSurfaceVariant, background),
            Triple(
                "missing bookmark",
                missingEntry.compositeOver(background),
                background
            ),
            Triple(
                "missing selected bookmark",
                missingEntry.compositeOver(surfaceVariant),
                surfaceVariant
            ),
            Triple(
                "card label on a white picture",
                NotekeaColors.onImage,
                shadeOverWhite(scrim)
            ),
            Triple("muted on surface", onSurfaceVariant, surface),
            Triple("muted on variant", onSurfaceVariant, surfaceVariant),
            Triple("button text", onPrimary, primary),
            Triple("selected text", onPrimaryContainer, primaryContainer),
            Triple("tag text", onTertiary, tertiary),
            Triple("link on page", primary, background),
            Triple("link on surface", primary, surface),
            // The macOS redesign's sidebar and chrome (4A), and the source list's filled selection (2A).
            Triple("ink on sidebar", onSurface, sidebarSurface),
            Triple("muted on sidebar", onSurfaceVariant, sidebarSurface),
            Triple("link on sidebar", primary, sidebarSurface),
            Triple("selected row", onPrimary, primary),
            Triple("selected row without the keyboard", onSurface, outline),
            Triple("ink on chrome", onSurface, chromeSurface),
            Triple("muted on chrome", onSurfaceVariant, chromeSurface)
        )
    }

    private companion object {
        const val CARD_SHADE_ALPHA = 0.7f
    }
}
