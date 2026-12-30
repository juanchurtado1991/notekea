package app.notekea.core.presentation.designsystem.components.menus

import androidx.compose.ui.input.key.Key
import app.notekea.core.presentation.designsystem.components.fields.SUBMIT_KEYS

enum class PaletteKeyAction {
    MOVE_DOWN,
    MOVE_UP,
    CONFIRM,
    DISMISS,
    SWITCH;

    companion object {
        fun of(key: Key, isShiftPressed: Boolean, canSwitch: Boolean): PaletteKeyAction? = when {
            key == Key.DirectionDown -> MOVE_DOWN

            key == Key.DirectionUp -> MOVE_UP

            key in SUBMIT_KEYS -> CONFIRM

            key == Key.Escape -> DISMISS

            key == Key.Tab &&
                !isShiftPressed &&
                canSwitch -> SWITCH

            else -> null
        }
    }
}
