package app.notekea.core.presentation.designsystem.components

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/** Like a browser's :focus-visible: a key turns it on, a click off, so a clicked control keeps no focus ring. */
class FocusVisibility {
    var isKeyboard by mutableStateOf(true)
        internal set
}
