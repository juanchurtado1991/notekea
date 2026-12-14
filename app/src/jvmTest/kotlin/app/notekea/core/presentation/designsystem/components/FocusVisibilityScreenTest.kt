package app.notekea.core.presentation.designsystem.components

import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.InternalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEvent
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.unit.Density
import androidx.compose.ui.use
import app.notekea.core.presentation.UiThread
import kotlin.test.Test
import kotlin.test.assertEquals

/** A click takes the focus ring away and a key brings it back, as a browser's :focus-visible. */
@OptIn(InternalComposeUiApi::class)
class FocusVisibilityScreenTest {
    @Test
    fun `a click hides the focus ring, a key shows it again`() {
        val visibility = FocusVisibility()
        val seen = mutableListOf<Boolean>()
        val focus = FocusRequester()

        UiThread.run {
            ImageComposeScene(width = SIZE, height = SIZE, density = Density(density = 1f)) {
                // Keys reach what holds the focus, as a window's content does.
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .followsFocusInput(visibility = visibility)
                        .focusRequester(focusRequester = focus)
                        .focusable()
                )
            }.use { scene ->
                scene.render(nanoTime = 0L)
                focus.requestFocus()
                scene.render(nanoTime = 0L)
                seen += visibility.isKeyboard
                scene.sendPointerEvent(eventType = PointerEventType.Press, position = MIDDLE)
                scene.sendPointerEvent(eventType = PointerEventType.Release, position = MIDDLE)
                seen += visibility.isKeyboard
                scene.sendKeyEvent(event = KeyEvent(key = Key.Tab, type = KeyEventType.KeyDown))
                seen += visibility.isKeyboard
            }
        }

        assertEquals(
            expected = listOf(true, false, true),
            actual = seen
        )
    }

    // CI of #265: a menu clicked in one test hid the focus rings of every scene after it, all sharing one default.
    @Test
    fun `outside a window no focus visibility is shared between compositions`() {
        val given = mutableListOf<FocusVisibility?>()

        UiThread.run {
            repeat(times = 2) {
                ImageComposeScene(width = SIZE, height = SIZE, density = Density(density = 1f)) {
                    given += LocalFocusVisibility.current
                }.use { scene -> scene.render(nanoTime = 0L) }
            }
        }

        assertEquals(
            expected = listOf<FocusVisibility?>(null, null),
            actual = given
        )
    }

    private companion object {
        const val SIZE = 100
        val MIDDLE = Offset(x = 50f, y = 50f)
    }
}
