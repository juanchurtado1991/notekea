package app.notekea.core.presentation.designsystem.components

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

class FocusVisibility {
    var isKeyboard by mutableStateOf(true)
        internal set
}
