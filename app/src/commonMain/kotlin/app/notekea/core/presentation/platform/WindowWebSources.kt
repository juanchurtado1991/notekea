package app.notekea.core.presentation.platform

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/**
 * The open vault's web sources for Settings, which is drawn over the window, not inside the vault. [daysSinceUpdate] is
 * 0 for today and null for never; [updateNow] is null while no vault is open.
 */
class WindowWebSources {
    var updateNow: (() -> Unit)? by mutableStateOf(null)
    var daysSinceUpdate: Int? by mutableStateOf(null)
    var isUpdating: Boolean by mutableStateOf(false)

    /** The last requested update read none of its pages; Settings says so, since it runs without its dialog. */
    var hasFailed: Boolean by mutableStateOf(false)
}
