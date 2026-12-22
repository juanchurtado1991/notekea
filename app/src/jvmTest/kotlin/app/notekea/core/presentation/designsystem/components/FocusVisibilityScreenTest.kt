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
            ImageComposeScene(width = SIZE, height = SIZE, density = Density(1f)) {
                // Keys reach what holds the focus, as a window's content does.
                Box(
                    Modifier
                        .fillMaxSize()
                        .followsFocusInput(visibility = visibility)
                        .focusRequester(focus)
                        .focusable()
                )
            }.use { scene ->
                scene.render(0L)
                focus.requestFocus()
                scene.render(0L)
                seen += visibility.isKeyboard
                scene.sendPointerEvent(PointerEventType.Press, MIDDLE)
                scene.sendPointerEvent(PointerEventType.Release, MIDDLE)
                seen += visibility.isKeyboard
                scene.sendKeyEvent(KeyEvent(Key.Tab, KeyEventType.KeyDown))
                seen += visibility.isKeyboard
            }
        }

        assertEquals(
            listOf(true, false, true),
            seen
        )
    }

    // CI of #265: a menu clicked in one test hid the focus rings of every scene after it, all sharing one default.
    @Test
    fun `outside a window no focus visibility is shared between compositions`() {
        val given = mutableListOf<FocusVisibility?>()

        UiThread.run {
            repeat(2) {
                ImageComposeScene(width = SIZE, height = SIZE, density = Density(1f)) {
                    given += LocalFocusVisibility.current
                }.use { scene -> scene.render(0L) }
            }
        }

        assertEquals(
            listOf<FocusVisibility?>(null, null),
            given
        )
    }

    private companion object {
        const val SIZE = 100
        val MIDDLE = Offset(50f, 50f)
    }
}
