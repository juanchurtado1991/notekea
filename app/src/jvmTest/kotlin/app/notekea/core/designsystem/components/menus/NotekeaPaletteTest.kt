package app.notekea.core.designsystem.components.menus

import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.InternalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEvent
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.unit.Density
import androidx.compose.ui.use
import app.notekea.core.designsystem.theme.NotekeaTheme
import app.notekea.core.ui.SceneClock
import app.notekea.core.ui.UiThread
import java.awt.event.KeyEvent as AwtKeyEvent
import javax.swing.JPanel
import kotlin.test.Test
import kotlin.test.assertEquals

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

        assertEquals(listOf(GIVEN + TYPED), queries)
    }

    @OptIn(InternalComposeUiApi::class)
    @Test
    fun `an open palette keeps the keyboard when what is under it asks for it`() {
        var confirms = 0
        val note = FocusRequester()

        UiThread.run {
            ImageComposeScene(WINDOW_WIDTH, WINDOW_HEIGHT, Density(DENSITY)) {
                NotekeaTheme(false) {
                    BasicTextField(rememberTextFieldState(), Modifier.focusRequester(note))

                    NotekeaPalette("", {}, PLACEHOLDER, {}, { confirms++ }, {}) {}
                }
            }.use { scene ->
                clock.settle(scene)
                note.requestFocus()
                clock.render(scene)
                scene.sendKeyEvent(KeyEvent(Key.Enter, KeyEventType.KeyDown))
                clock.render(scene)
            }
        }

        assertEquals(1, confirms)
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
