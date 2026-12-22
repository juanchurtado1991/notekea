package app.notekea.core.appearance.data

import app.notekea.core.appearance.domain.Appearance
import app.notekea.core.appearance.domain.AppearanceStore
import app.notekea.core.appearance.domain.ColorTheme
import app.notekea.core.appearance.domain.ThemeMode
import app.notekea.core.domain.AppDispatchers
import app.notekea.core.preferences.data.HeldSetting
import com.russhwolf.settings.Settings
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

/**
 * [AppearanceStore] on Multiplatform Settings: `app.theme` and `app.theme_mode`, by their ids, and `app.reduce_motion`.
 * It is read once, on the first [observe], and then held, so every window sees each [save] at once.
 */
class SettingsAppearanceStore(
    private val settings: Settings,
    private val dispatchers: AppDispatchers
) : AppearanceStore {
    private val held = HeldSetting(dispatchers, ::read, ::write)

    override fun observe(): Flow<Appearance> = held.observe()

    override suspend fun save(appearance: Appearance) = held.save(appearance)

    private fun write(appearance: Appearance) {
        settings.putString(THEME_KEY, appearance.theme.id)
        settings.putString(MODE_KEY, appearance.mode.id)
        settings.putBoolean(REDUCE_MOTION_KEY, appearance.reduceMotion)
        settings.putBoolean(SYSTEM_ACCENT_KEY, appearance.usesSystemAccent)
    }

    private fun read(): Appearance = Appearance(
        ColorTheme.fromId(settings.getStringOrNull(THEME_KEY)),
        ThemeMode.fromId(settings.getStringOrNull(MODE_KEY)),
        settings.getBoolean(REDUCE_MOTION_KEY, false),
        settings.getBoolean(SYSTEM_ACCENT_KEY, false)
    )

    private companion object {
        const val MODE_KEY = "app.theme_mode"
        const val REDUCE_MOTION_KEY = "app.reduce_motion"
        const val SYSTEM_ACCENT_KEY = "app.system_accent"
        const val THEME_KEY = "app.theme"
    }
}
