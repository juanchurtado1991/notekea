package app.notekea.core.presentation.platform

import androidx.compose.runtime.mutableStateListOf
import androidx.compose.ui.input.key.KeyEvent
import app.notekea.core.platform.domain.Shortcut
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.TimeMark
import kotlin.time.TimeSource

class ShortcutDispatcher(private val clock: TimeSource = TimeSource.Monotonic) {
    private val actions = mutableStateListOf<Action>()
    private var lastPressed: Shortcut? = null
    private var lastPressedAt: TimeMark? = null

    fun dispatch(event: KeyEvent): Boolean {
        val action = actions.lastOrNull { it.shortcut.matches(event) }

        if (action != null) {
            lastPressed = action.shortcut
            lastPressedAt = clock.markNow()
        }

        return run(action)
    }

    /** A menu whose key the window just handled does nothing, so one press never acts twice. */
    fun trigger(shortcut: Shortcut): Boolean {
        val pressedAt = lastPressedAt

        val wasJustPressed =
            lastPressed == shortcut &&
                pressedAt != null &&
                pressedAt.elapsedNow() < SAME_PRESS

        if (wasJustPressed) return true

        return run(actions.lastOrNull { it.shortcut == shortcut })
    }

    fun register(shortcut: Shortcut, onTrigger: () -> Unit): () -> Unit {
        val action = Action(shortcut, onTrigger)
        actions += action
        return { actions -= action }
    }

    private fun run(action: Action?): Boolean {
        action?.onTrigger?.invoke()
        return action != null
    }

    private class Action(val shortcut: Shortcut, val onTrigger: () -> Unit)

    private companion object {
        val SAME_PRESS = 250.milliseconds
    }
}
