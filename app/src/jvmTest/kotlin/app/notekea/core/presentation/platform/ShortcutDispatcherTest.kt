package app.notekea.core.presentation.platform

import androidx.compose.ui.InternalComposeUiApi
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEvent
import androidx.compose.ui.input.key.KeyEventType
import app.notekea.core.platform.domain.Shortcut
import app.notekea.core.platform.domain.ShortcutKey
import app.notekea.core.platform.domain.ShortcutModifier
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Duration.Companion.seconds
import kotlin.time.TestTimeSource

/**
 * Drives the dispatcher with desktop Compose key events, the type the window forwards from `onPreviewKeyEvent`.
 * Compose's `KeyEvent(key, type, …)` factory is the only way to build one outside a window, and it is marked
 * internal; the opt-in is limited to this test.
 */
@OptIn(InternalComposeUiApi::class)
class ShortcutDispatcherTest {
    private val openFolder = Shortcut(
        ShortcutKey.O,
        setOf(ShortcutModifier.CONTROL)
    )
    private val dispatcher = ShortcutDispatcher()

    @Test
    fun `a registered shortcut handles its key press and nothing else`() {
        var triggered = 0

        dispatcher.register(openFolder) {
            triggered++
        }

        val handled = listOf(
            dispatcher.dispatch(
                keyEvent(KeyEventType.KeyDown, true)
            ),
            dispatcher.dispatch(
                keyEvent(KeyEventType.KeyUp, true)
            ),
            dispatcher.dispatch(
                keyEvent(KeyEventType.KeyDown, false)
            )
        )

        assertEquals(
            listOf(true, false, false),
            handled
        )

        assertEquals(1, triggered)
    }

    @Test
    fun `the newest registration runs, and unregistering removes it`() {
        val calls = mutableListOf<String>()
        dispatcher.register(openFolder) { calls += FIRST }
        val unregister = dispatcher.register(openFolder) { calls += SECOND }

        dispatcher.dispatch(
            keyEvent(KeyEventType.KeyDown, true)
        )

        unregister()

        dispatcher.dispatch(
            keyEvent(KeyEventType.KeyDown, true)
        )

        assertEquals(
            listOf(SECOND, FIRST),
            calls
        )
    }

    private fun keyEvent(
        type: KeyEventType,
        isCtrlPressed: Boolean
    ): KeyEvent = KeyEvent(Key.O, type, isCtrlPressed = isCtrlPressed)

    @Test
    fun `a menu's item does what its shortcut does, and nothing when no screen has it`() {
        var opened = 0

        val before = dispatcher.trigger(openFolder)
        dispatcher.register(openFolder) { opened += 1 }
        val after = dispatcher.trigger(openFolder)

        assertEquals(
            listOf(false, true, 1),
            listOf(before, after, opened)
        )
    }

    @Test
    fun `a key press the window handled is not done again by the menu that sees it too`() {
        val clock = TestTimeSource()
        val withClock = ShortcutDispatcher(clock)
        var opened = 0

        withClock.register(openFolder) { opened += 1 }

        withClock.dispatch(
            keyEvent(KeyEventType.KeyDown, true)
        )

        withClock.trigger(openFolder)
        clock += 1.seconds
        withClock.trigger(openFolder)

        assertEquals(2, opened)
    }

    companion object {
        private const val FIRST = "first"
        private const val SECOND = "second"
    }
}
