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
import app.notekea.core.ui.headlessScene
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
            headlessScene(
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
            headlessScene(WINDOW_WIDTH, WINDOW_HEIGHT, Density(DENSITY)) {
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

    @Test
    fun `Tab reaches the rows and comes back to where one types, and Escape closes from a row`() {
        val typed = mutableListOf<String>()
        var confirms = 0
        var dismissals = 0

        UiThread.run {
            headlessScene(WINDOW_WIDTH, WINDOW_HEIGHT, Density(DENSITY)) {
                NotekeaTheme(false) {
                    NotekeaPalette("", {}, PLACEHOLDER, {}, { confirms++ }, { dismissals++ }) {
                        NotekeaPaletteItem("Row", { typed += "row" })
                    }
                }
            }.use { scene ->
                clock.settle(scene)

                listOf(Key.Tab, Key.Enter, Key.Escape, Key.Tab, Key.Enter).forEach { press(scene, it) }
            }
        }

        assertEquals(Triple(listOf("row"), 1, 1), Triple(typed, confirms, dismissals))
    }

    @Test
    fun `with no rows, neither Tab nor Shift and Tab take the keyboard out of an open palette`() {
        var confirms = 0
        var dismissals = 0

        UiThread.run {
            headlessScene(WINDOW_WIDTH, WINDOW_HEIGHT, Density(DENSITY)) {
                NotekeaTheme(false) {
                    BasicTextField(rememberTextFieldState())

                    NotekeaPalette("", {}, PLACEHOLDER, {}, { confirms++ }, { dismissals++ }) {}
                }
            }.use { scene ->
                clock.settle(scene)
                press(scene, Key.Tab)
                press(scene, Key.Enter)
                press(scene, Key.Tab, isShiftPressed = true)
                press(scene, Key.Enter)
                press(scene, Key.Escape)
            }
        }

        assertEquals(2 to 1, confirms to dismissals)
    }

    @OptIn(InternalComposeUiApi::class)
    private fun press(scene: ImageComposeScene, key: Key, isShiftPressed: Boolean = false) {
        listOf(KeyEventType.KeyDown, KeyEventType.KeyUp).forEach {
            scene.sendKeyEvent(KeyEvent(key, it, isShiftPressed = isShiftPressed))
        }

        clock.render(scene)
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
