package app.notekea.core.presentation.platform

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

class WindowWebSources {
    var updateNow: (() -> Unit)? by mutableStateOf(null)
    var daysSinceUpdate: Int? by mutableStateOf(null)
    var isUpdating: Boolean by mutableStateOf(false)

    var hasFailed: Boolean by mutableStateOf(false)
}
