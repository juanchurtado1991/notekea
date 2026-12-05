package app.notekea.core.appearance.domain

import kotlin.test.Test
import kotlin.test.assertEquals

/** The chat names a theme as a person does, by its name, never by the id it is kept as. */
class ColorThemeNamesTest {
    @Test
    fun `a theme is found by its name in what was asked, and an unknown one is not`() {
        assertEquals(
            expected = listOf(ColorTheme.HARBOR, ColorTheme.SKY, ColorTheme.FOREST, null, null),
            actual = listOf("Harbor", "the sky theme", "forest_theme", "workspace blue", "ocean")
                .map { ColorTheme.named(words = it) }
        )
    }
}
