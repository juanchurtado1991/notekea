package app.notekea.core.appearance.domain

import kotlin.test.Test
import kotlin.test.assertEquals

class ColorThemeNamesTest {
    @Test
    fun `a theme is found by its name in what was asked, and an unknown one is not`() {
        assertEquals(
            listOf(ColorTheme.HARBOR, ColorTheme.SKY, ColorTheme.FOREST, null, null),
            listOf("Harbor", "the sky theme", "forest_theme", "workspace blue", "ocean")
                .map { ColorTheme.named(it) }
        )
    }
}
