package app.notekea.core.presentation.designsystem.components

import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.InternalComposeUiApi
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEvent
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.unit.Density
import androidx.compose.ui.use
import app.notekea.core.presentation.SceneClock
import app.notekea.core.presentation.UiThread
import app.notekea.core.presentation.designsystem.components.menus.NotekeaPalette
import app.notekea.core.presentation.designsystem.theme.NotekeaTheme
import java.awt.event.KeyEvent as AwtKeyEvent
import javax.swing.JPanel
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * The palette's search field opened with text already typed (a `#tag` to search, the selected text to tag) puts the
 * cursor after it, so typing continues the text.
 */
class NotekeaPaletteTest {
    private val clock = SceneClock(3)

    @OptIn(InternalComposeUiApi::class)
    @Test
    fun `text given when the palette opens is continued by typing`() {
        val queries = mutableListOf<String>()

        UiThread.run {
            ImageComposeScene(
                width = WINDOW_WIDTH,
                height = WINDOW_HEIGHT,
                density = Density(DENSITY)
            ) {
                NotekeaTheme(false) {
                    NotekeaPalette(
                        GIVEN,
                        { queries += it },
                        PLACEHOLDER,
                        {},
                        {},
                        {}
                    ) {}
                }
            }.use { scene ->
                clock.settle(scene)

                val typed = AwtKeyEvent(
                    JPanel(),
                    AwtKeyEvent.KEY_TYPED,
                    0L,
                    0,
                    AwtKeyEvent.VK_UNDEFINED,
                    TYPED
                )

                scene.sendKeyEvent(
                    KeyEvent(
                        Key.Unknown,
                        KeyEventType.Unknown,
                        TYPED.code,
                        nativeEvent = typed
                    )
                )

                clock.render(scene)
            }
        }

        assertEquals(
            listOf(GIVEN + TYPED),
            queries
        )
    }

    companion object {
        private const val DENSITY = 1.5f
        private const val GIVEN = "#trav"
        private const val PLACEHOLDER = "Search"
        private const val TYPED = 'e'
        private const val WINDOW_HEIGHT = 480
        private const val WINDOW_WIDTH = 900
    }
}
