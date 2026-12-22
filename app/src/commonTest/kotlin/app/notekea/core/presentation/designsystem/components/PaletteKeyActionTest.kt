package app.notekea.core.presentation.designsystem.components

import androidx.compose.ui.input.key.Key
import app.notekea.core.presentation.designsystem.components.menus.PaletteKeyAction
import kotlin.test.Test
import kotlin.test.assertEquals

class PaletteKeyActionTest {
    @Test
    fun `arrows move, enter confirms, esc closes, and other keys type`() {
        assertEquals(
            listOf(
                PaletteKeyAction.MOVE_DOWN,
                PaletteKeyAction.MOVE_UP,
                PaletteKeyAction.CONFIRM,
                PaletteKeyAction.CONFIRM,
                PaletteKeyAction.DISMISS,
                null
            ),
            listOf(
                Key.DirectionDown,
                Key.DirectionUp,
                Key.Enter,
                Key.NumPadEnter,
                Key.Escape,
                Key.A
            ).map { PaletteKeyAction.of(it, false, true) }
        )
    }

    @Test
    fun `tab switches only when the palette can switch, and never with shift`() {
        assertEquals(
            listOf(PaletteKeyAction.SWITCH, null, null),
            listOf(
                false to true,
                true to true,
                false to false
            ).map { (isShiftPressed, canSwitch) ->
                PaletteKeyAction.of(
                    Key.Tab,
                    isShiftPressed,
                    canSwitch
                )
            }
        )
    }
}
