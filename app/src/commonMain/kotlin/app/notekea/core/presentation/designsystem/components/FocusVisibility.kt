package app.notekea.core.presentation.designsystem.components

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/**
 * Whether the keyboard moves the focus now, as a browser's :focus-visible: a key makes it so, a click undoes it, so a
 * clicked control does not keep a focus ring ([focusBorder]) that no key put there.
 */
class FocusVisibility {
    var isKeyboard by mutableStateOf(value = true)
        internal set
}
