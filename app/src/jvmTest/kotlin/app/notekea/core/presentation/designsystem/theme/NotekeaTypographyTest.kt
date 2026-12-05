package app.notekea.core.presentation.designsystem.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.use
import app.notekea.core.presentation.UiThread
import kotlin.test.Test
import kotlin.test.assertEquals

/** A note is read in its own serif, its headings too, while every interface text keeps the interface's family. */
class NotekeaTypographyTest {
    @Test
    fun `the note's slots share one family and every interface slot another`() {
        var note = emptySet<FontFamily?>()
        var ui = emptySet<FontFamily?>()

        UiThread.run {
            ImageComposeScene(width = SIZE, height = SIZE) {
                NotekeaTheme(darkTheme = false) {
                    val typography = MaterialTheme.typography

                    SideEffect {
                        note = setOf(
                            typography.displayMedium.fontFamily,
                            typography.displaySmall.fontFamily,
                            typography.bodyLarge.fontFamily
                        )

                        ui = setOf(
                            typography.bodyMedium.fontFamily,
                            typography.bodySmall.fontFamily,
                            typography.titleMedium.fontFamily,
                            typography.labelLarge.fontFamily,
                            typography.headlineSmall.fontFamily
                        )
                    }
                }
            }.use { it.render() }
        }

        assertEquals(
            expected = listOf(1, 1, false),
            actual = listOf(note.size, ui.size, note.first() == ui.first())
        )
    }

    private companion object {
        const val SIZE = 10
    }
}
