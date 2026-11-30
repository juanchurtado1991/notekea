package app.notekea.core.presentation.platform

import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEvent
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isAltPressed
import androidx.compose.ui.input.key.isCtrlPressed
import androidx.compose.ui.input.key.isMetaPressed
import androidx.compose.ui.input.key.isShiftPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.type
import app.notekea.core.platform.domain.OperatingSystem
import app.notekea.core.platform.domain.Shortcut
import app.notekea.core.platform.domain.ShortcutKey
import app.notekea.core.platform.domain.ShortcutModifier

/*
 * Domain shortcuts in the UI: labels written the way each operating system writes them (⌘O on macOS, Ctrl+O
 * elsewhere, modifiers in the platform's canonical order, named keys as their symbols on macOS) and matching against
 * Compose key events.
 */

private const val ALT_NAME = "Alt"
private const val BACKSLASH_NAME = "\\"
private const val BACKSPACE_NAME = "Backspace"
private const val CONTROL_NAME = "Ctrl"
private const val DELETE_NAME = "Delete"
private const val ENTER_NAME = "Enter"
private const val EQUALS_NAME = "="
private const val COMMA_NAME = ","
private const val MINUS_NAME = "-"
private const val KEY_SEPARATOR = "+"
private const val DIGIT_PREFIX = "DIGIT_"
private const val DOWN_ARROW = "↓"
private const val LEFT_ARROW = "←"
private const val MAC_TAB_SYMBOL = "⇥"
private const val RIGHT_ARROW = "→"
private const val MAC_ALT_SYMBOL = "⌥"
private const val MAC_BACKSPACE_SYMBOL = "⌫"
private const val MAC_COMMAND_SYMBOL = "⌘"
private const val MAC_CONTROL_SYMBOL = "⌃"
private const val MAC_DELETE_SYMBOL = "⌦"
private const val MAC_ENTER_SYMBOL = "↩"
private const val MAC_SHIFT_SYMBOL = "⇧"
private const val SHIFT_NAME = "Shift"
private const val TAB_NAME = "Tab"
private const val WINDOWS_KEY_NAME = "Win"
private val MODIFIER_ORDER = listOf(
    ShortcutModifier.CONTROL,
    ShortcutModifier.ALT,
    ShortcutModifier.SHIFT,
    ShortcutModifier.COMMAND
)

fun Shortcut.label(operatingSystem: OperatingSystem): String = keys(
    operatingSystem = operatingSystem
).joinToString(
    separator = if (operatingSystem == OperatingSystem.MACOS) "" else KEY_SEPARATOR
)

/** The shortcut's keys one by one, as keycaps show them: modifiers first, in the platform's order. */
fun Shortcut.keys(operatingSystem: OperatingSystem): List<String> {
    val ordered = MODIFIER_ORDER.filter {
        it in modifiers
    }

    return when (operatingSystem) {
        OperatingSystem.MACOS -> {
            ordered.map { it.macSymbol() } + key.macLabel()
        }

        OperatingSystem.LINUX, OperatingSystem.WINDOWS -> {
            ordered.map { it.displayName() } +
                key.displayName()
        }
    }
}

fun Shortcut.matches(event: KeyEvent): Boolean = event.type == KeyEventType.KeyDown && matches(
    key = event.key,
    pressedModifiers = event.pressedModifiers()
)

fun Shortcut.matches(
    key: Key,
    pressedModifiers: Set<ShortcutModifier>
): Boolean = key == this.key.composeKey() && pressedModifiers == modifiers

private fun KeyEvent.pressedModifiers(): Set<ShortcutModifier> = buildSet {
    if (isAltPressed) add(element = ShortcutModifier.ALT)
    if (isMetaPressed) add(element = ShortcutModifier.COMMAND)
    if (isCtrlPressed) add(element = ShortcutModifier.CONTROL)
    if (isShiftPressed) add(element = ShortcutModifier.SHIFT)
}

internal fun ShortcutKey.composeKey(): Key = when (this) {
    ShortcutKey.DIGIT_0 -> Key.Zero
    ShortcutKey.DIGIT_1 -> Key.One
    ShortcutKey.DIGIT_2 -> Key.Two
    ShortcutKey.DIGIT_3 -> Key.Three
    ShortcutKey.DIGIT_4 -> Key.Four
    ShortcutKey.DIGIT_5 -> Key.Five
    ShortcutKey.DIGIT_6 -> Key.Six
    ShortcutKey.DIGIT_7 -> Key.Seven
    ShortcutKey.DIGIT_8 -> Key.Eight
    ShortcutKey.DIGIT_9 -> Key.Nine
    ShortcutKey.DOWN -> Key.DirectionDown
    ShortcutKey.B -> Key.B
    ShortcutKey.BACKSLASH -> Key.Backslash
    ShortcutKey.BACKSPACE -> Key.Backspace
    ShortcutKey.D -> Key.D
    ShortcutKey.DELETE -> Key.Delete
    ShortcutKey.E -> Key.E
    ShortcutKey.ENTER -> Key.Enter
    ShortcutKey.EQUALS -> Key.Equals
    ShortcutKey.COMMA -> Key.Comma
    ShortcutKey.F -> Key.F
    ShortcutKey.G -> Key.G
    ShortcutKey.F2 -> Key.F2
    ShortcutKey.F4 -> Key.F4
    ShortcutKey.I -> Key.I
    ShortcutKey.K -> Key.K
    ShortcutKey.L -> Key.L
    ShortcutKey.LEFT -> Key.DirectionLeft
    ShortcutKey.MINUS -> Key.Minus
    ShortcutKey.N -> Key.N
    ShortcutKey.O -> Key.O
    ShortcutKey.P -> Key.P
    ShortcutKey.Q -> Key.Q
    ShortcutKey.RIGHT -> Key.DirectionRight
    ShortcutKey.S -> Key.S
    ShortcutKey.T -> Key.T
    ShortcutKey.TAB -> Key.Tab
    ShortcutKey.V -> Key.V
    ShortcutKey.W -> Key.W
}

/** How keys with a name of their own are written; the others are written as their letter or digit. */
private val KEY_NAMES = mapOf(
    ShortcutKey.BACKSLASH to BACKSLASH_NAME,
    ShortcutKey.BACKSPACE to BACKSPACE_NAME,
    ShortcutKey.DELETE to DELETE_NAME,
    ShortcutKey.ENTER to ENTER_NAME,
    ShortcutKey.EQUALS to EQUALS_NAME,
    ShortcutKey.COMMA to COMMA_NAME,
    ShortcutKey.DOWN to DOWN_ARROW,
    ShortcutKey.LEFT to LEFT_ARROW,
    ShortcutKey.MINUS to MINUS_NAME,
    ShortcutKey.RIGHT to RIGHT_ARROW,
    ShortcutKey.TAB to TAB_NAME
)

/** How macOS writes keys as symbols; the others as on every system. */
private val MAC_KEY_SYMBOLS = mapOf(
    ShortcutKey.BACKSPACE to MAC_BACKSPACE_SYMBOL,
    ShortcutKey.DELETE to MAC_DELETE_SYMBOL,
    ShortcutKey.ENTER to MAC_ENTER_SYMBOL,
    ShortcutKey.TAB to MAC_TAB_SYMBOL
)

private fun ShortcutKey.displayName(): String =
    KEY_NAMES[this] ?: name.removePrefix(prefix = DIGIT_PREFIX)

private fun ShortcutKey.macLabel(): String = MAC_KEY_SYMBOLS[this] ?: displayName()

private fun ShortcutModifier.displayName(): String = when (this) {
    ShortcutModifier.ALT -> ALT_NAME
    ShortcutModifier.COMMAND -> WINDOWS_KEY_NAME
    ShortcutModifier.CONTROL -> CONTROL_NAME
    ShortcutModifier.SHIFT -> SHIFT_NAME
}

private fun ShortcutModifier.macSymbol(): String = when (this) {
    ShortcutModifier.ALT -> MAC_ALT_SYMBOL
    ShortcutModifier.COMMAND -> MAC_COMMAND_SYMBOL
    ShortcutModifier.CONTROL -> MAC_CONTROL_SYMBOL
    ShortcutModifier.SHIFT -> MAC_SHIFT_SYMBOL
}
