package app.notekea.core.designsystem.components

import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.unit.Density
import app.notekea.core.designsystem.theme.NotekeaTheme
import kotlin.test.Test
import kotlin.test.assertEquals
import org.jetbrains.skia.Bitmap
import org.jetbrains.skia.Color

class NotekeaCloseButtonTest {
    private fun hasRed(isDark: Boolean): Boolean {
        val scene = ImageComposeScene(
            SIZE,
            SIZE,
            Density(2f)
        ) {
            NotekeaTheme(isDark) { NotekeaCloseButton("Close", {}) }
        }

        val bitmap = Bitmap.makeFromImage(scene.render())
        scene.close()

        return (0 until SIZE).any { x ->
            (0 until SIZE).any { y ->
                val color = bitmap.getColor(x, y)

                Color.getA(color = color) > OPAQUE &&
                    Color.getR(color = color) > Color.getG(color = color) + REDDER &&
                    Color.getR(color = color) > Color.getB(color = color) + REDDER
            }
        }
    }

    @Test
    fun `the close button is not red in the light or the dark theme`() {
        assertEquals(listOf(false, false), listOf(hasRed(false), hasRed(true)))
    }

    private companion object {
        const val SIZE = 96
        const val OPAQUE = 200
        const val REDDER = 60
    }
}
