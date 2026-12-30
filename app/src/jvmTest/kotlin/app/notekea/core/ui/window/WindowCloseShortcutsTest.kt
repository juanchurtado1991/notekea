package app.notekea.core.ui.window

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.InternalComposeUiApi
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEvent
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.use
import app.notekea.core.designsystem.preview.PreviewPlatformConventions
import app.notekea.core.ui.UiThread
import app.notekea.core.ui.shortcuts.LocalShortcutDispatcher
import app.notekea.core.ui.shortcuts.ShortcutDispatcher
import kotlin.test.Test
import kotlin.test.assertEquals

@OptIn(InternalComposeUiApi::class)
class WindowCloseShortcutsTest {
    @Test
    fun `the quit shortcut and Close window ask to close, and Close tab does not`() {
        val dispatcher = ShortcutDispatcher()
        var closes = 0

        UiThread.run {
            ImageComposeScene(width = SIZE, height = SIZE) {
                CompositionLocalProvider(LocalShortcutDispatcher provides dispatcher) {
                    WindowCloseShortcuts(
                        PreviewPlatformConventions.linux,
                        {
                            closes++
                        }
                    )
                }
            }.use { scene ->
                scene.render()
                dispatcher.dispatch(key(Key.Q))

                dispatcher.dispatch(key(Key.W, true))

                dispatcher.dispatch(key(Key.W))
            }
        }

        assertEquals(2, closes)
    }

    private fun key(key: Key, isShiftPressed: Boolean = false): KeyEvent = KeyEvent(
        key,
        KeyEventType.KeyDown,
        isCtrlPressed = true,
        isShiftPressed = isShiftPressed
    )

    private companion object {
        const val SIZE = 100
    }
}
