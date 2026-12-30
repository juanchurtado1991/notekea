package app.notekea.core.platform.domain

import kotlinx.coroutines.flow.Flow

/** On Linux Compose always answers light; null when the system does not say either. */
interface SystemAppearance {
    fun observeDarkTheme(): Flow<Boolean?>
}
