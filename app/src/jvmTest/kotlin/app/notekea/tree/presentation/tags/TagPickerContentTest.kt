package app.notekea.tree.presentation.tags

import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.unit.Density
import androidx.compose.ui.use
import app.notekea.core.presentation.SceneClock
import app.notekea.core.presentation.UiThread
import app.notekea.core.presentation.click
import app.notekea.core.presentation.designsystem.theme.NotekeaTheme
import kotlin.test.Test
import kotlin.test.assertEquals

/** The tag picker palette, rendered headless on the AWT event thread: a click on a row adds that tag. */
class TagPickerContentTest {
    @Test
    fun `clicking a tag or the new tag row chooses it`() {
        val intents = mutableListOf<TagPickerIntent>()

        UiThread.run {
            ImageComposeScene(
                width = WINDOW_WIDTH,
                height = WINDOW_HEIGHT,
                density = Density(DENSITY)
            ) {
                NotekeaTheme(false) {
                    TagPickerContent(
                        TagPickerState(
                            true,
                            "rec",
                            listOf(
                                TagPickerRow("recipe"),
                                TagPickerRow("rec", true)
                            )
                        ),
                        {
                            if (it is TagPickerIntent.OnRowClick) intents += it
                        }
                    )
                }
            }.use { scene ->
                val clock = SceneClock(3)
                clock.settle(scene)

                listOf(FIRST_ROW, SECOND_ROW).forEach { position ->
                    scene.click(position) { clock.render(scene) }
                }
            }
        }

        assertEquals(
            listOf<TagPickerIntent>(
                TagPickerIntent.OnRowClick(0),
                TagPickerIntent.OnRowClick(1)
            ),
            intents
        )
    }

    companion object {
        private const val DENSITY = 1.5f
        private const val WINDOW_HEIGHT = 640
        private const val WINDOW_WIDTH = 1200
        private val FIRST_ROW = Offset(600f, 200f)
        private val SECOND_ROW = Offset(600f, 260f)
    }
}
