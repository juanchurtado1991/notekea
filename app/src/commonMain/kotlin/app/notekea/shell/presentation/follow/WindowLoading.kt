package app.notekea.shell.presentation.follow

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/**
 * What the window has finished loading: the vault whose first scan ended ([loadedVault]), read by what must not show
 * over a loading window (the first-run welcome).
 */
class WindowLoading {
    var loadedVault: String? by mutableStateOf(null)
}
