package app.notekea.core.appearance.data

import app.notekea.core.appearance.domain.Appearance
import app.notekea.core.appearance.domain.AppearanceStore
import app.notekea.core.appearance.domain.ColorTheme
import app.notekea.core.appearance.domain.ThemeMode
import app.notekea.core.domain.AppDispatchers
import app.notekea.core.preferences.data.HeldSetting
import com.russhwolf.settings.Settings
import kotlinx.coroutines.flow.Flow

/** Read once, on the first [observe], and then held, so every window sees each [update] at once. */
class SettingsAppearanceStore(
    private val settings: Settings,
    private val dispatchers: AppDispatchers
) : AppearanceStore {
    private val held = HeldSetting(dispatchers, ::read, ::write)

    override fun observe(): Flow<Appearance> = held.observe()

    override suspend fun update(change: (Appearance) -> Appearance) = held.update(change)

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
