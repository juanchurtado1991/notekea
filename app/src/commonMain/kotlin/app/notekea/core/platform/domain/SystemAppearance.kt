package app.notekea.core.platform.domain

import kotlinx.coroutines.flow.Flow

/**
 * Where Compose cannot tell (on Linux it always answers light): null when the system does not say, so Compose's answer
 * is used. Emits again when the setting changes.
 */
interface SystemAppearance {
    fun observeDarkTheme(): Flow<Boolean?>
}
